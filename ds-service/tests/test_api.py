"""
Testes da API do ds-service (TestClient, modelo real carregado a partir de
ds-service/models/sentiment.joblib — sem mock).
"""
from fastapi.testclient import TestClient

from app.main import app


def test_health_expoe_todos_os_campos_no_modo_modelo():
    with TestClient(app) as client:
        response = client.get("/health")

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "ok"
    assert body["mode"] == "model"
    assert body["model_loaded"] is True
    assert isinstance(body["model_version"], str) and len(body["model_version"]) == 64
    assert body["fallback_reason"] is None
    assert set(body["classes"]) == {"Positivo", "Negativo"}


def test_predict_positivo_com_probabilidade_variavel():
    with TestClient(app) as client:
        response = client.post("/predict", json={"text": "produto excelente, recomendo muito"})

    assert response.status_code == 200
    body = response.json()
    assert body["label"] == "Positivo"
    assert body["probability"] not in (0.75, 0.85)
    assert 0.0 <= body["probability"] <= 1.0


def test_predict_negativo_com_probabilidade_variavel():
    with TestClient(app) as client:
        response = client.post("/predict", json={"text": "produto péssimo, veio com defeito"})

    assert response.status_code == 200
    body = response.json()
    assert body["label"] == "Negativo"
    assert body["probability"] not in (0.75, 0.85)


def test_texto_curto_e_rejeitado():
    with TestClient(app) as client:
        response = client.post("/predict", json={"text": "ab"})

    # "ab" é recusado pela validação do Pydantic (min_length=3 em PredictRequest)
    # com 422, antes de chegar à rota. A recusa de texto que fica curto depois
    # de tirar os espaços das pontas é coberta por
    # test_texto_curto_sem_os_espacos_das_pontas_e_rejeitado.
    assert response.status_code == 422


def test_texto_curto_sem_os_espacos_das_pontas_e_rejeitado():
    with TestClient(app) as client:
        response = client.post("/predict", json={"text": "  a"})

    assert response.status_code == 400


def test_texto_acima_de_2000_caracteres_e_rejeitado():
    with TestClient(app) as client:
        response = client.post("/predict", json={"text": "a" * 2001})

    assert response.status_code == 422


def test_texto_de_2000_caracteres_e_aceito():
    with TestClient(app) as client:
        response = client.post("/predict", json={"text": "produto excelente " + "a" * 1982})

    assert response.status_code == 200
    assert response.json()["label"] in ("Positivo", "Negativo")


def test_descricao_do_label_cita_so_as_classes_do_modelo_binario():
    descricao = app.openapi()["components"]["schemas"]["PredictResponse"]["properties"]["label"]["description"]

    assert "Neutro" not in descricao
    assert "Positivo" in descricao and "Negativo" in descricao
