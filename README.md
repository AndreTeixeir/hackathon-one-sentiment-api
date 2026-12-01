# Sentiment API - Hackathon One 🚀

[![CI](https://github.com/AndreTeixeir/hackathon-one-sentiment-api/actions/workflows/ci.yml/badge.svg)](https://github.com/AndreTeixeir/hackathon-one-sentiment-api/actions/workflows/ci.yml)

API para análise de sentimentos em textos utilizando Machine Learning, desenvolvida para a etapa final do Hackathon One.

## 📋 Visão Geral

Este projeto implementa uma solução de análise de sentimentos que classifica um texto como **Positivo** ou **Negativo**, com a probabilidade associada.

A solução integra um backend em **Java/Spring Boot** com um microserviço de **Data Science em Python**, orquestrados via Docker.

### Sobre o modelo

O classificador é `TF-IDF` + `LogisticRegression` (scikit-learn), treinado com **4.044 avaliações do parque de diversões Hopi Hari** — não é um modelo de e-commerce ou redes sociais, e a acurácia fora desse domínio não foi medida. É **binário**: não existe classe "Neutro" (decisão registrada em `docs/adr/ADR-004-modelo-treinado-e-contrato-binario.md`). O modelo também é sensível a acentuação — remover acentos do texto de entrada degrada a classificação.

Se o artefato do modelo não carregar, o serviço cai num fallback heurístico simples — de propósito, para não derrubar a API — mas isso é **sinalizado explicitamente** em `GET /api/v1/health` (`mode: "model"` ou `"fallback"`), nunca silencioso. Detalhes completos em `docs/ml-model-card.md`.

**Cadeia do modelo:** os `.pkl` de `datascience/` (`sentiment_model.pkl` e `tfidf_vectorizer.pkl`, saída do treino) → `datascience/build_pipeline.py` → `ds-service/models/sentiment.joblib`, o artefato que o `ds-service` carrega e que roda em produção.

## 🔗 Demonstração Online (Live Demo)

O projeto está implantado e acessível na Oracle Cloud Infrastructure (OCI).

> Infraestrutura e deploy em OCI (provisionamento da instância e scripts de automação): **André Teixeira**.

| Componente | URL |
| :--- | :--- |
| **API, Backend & Frontend** | [https://sentiment.andreteixeira.dev.br/](https://sentiment.andreteixeira.dev.br/) |
| **Documentação da API (Swagger)** | [https://sentiment.andreteixeira.dev.br/swagger-ui.html](https://sentiment.andreteixeira.dev.br/swagger-ui.html) |

O frontend é servido pelo próprio Spring Boot, na mesma origem da API — por isso a mesma URL.

## 📺 Vídeo de Demonstração

Assista ao vídeo de apresentação e demonstração do projeto:

[![Demonstração Sentiment API](http://img.youtube.com/vi/aOJWGQSNn5k/0.jpg)](https://www.youtube.com/watch?v=aOJWGQSNn5k)

---

## 🛠️ Tecnologias Utilizadas

| Camada | Tecnologias |
| :--- | :--- |
| **Backend** | Java 17, Spring Boot 3.2, Spring Data JPA, Lombok |
| **Data Science** | Python 3.11, FastAPI, Scikit-learn (o Pandas aparece só nos notebooks de treino, em `datascience/`) |
| **Banco de Dados** | PostgreSQL 15 |
| **Infraestrutura** | Docker, Docker Compose, Oracle Cloud (OCI) |

## 🏗️ Arquitetura do Sistema

O diagrama a seguir ilustra a arquitetura de microsserviços do projeto:

```mermaid
graph TD
    User[Cliente/Frontend] -->|HTTP/REST| Backend[Backend Spring Boot :8080]
    Backend -->|Persistência| DB[(PostgreSQL :5432)]
    Backend -->|Inferência ML| DS[DS Service Python :8000]
```

## 🚀 Como Executar Localmente

### Pré-requisitos

Certifique-se de ter o **Docker** e o **Docker Compose** instalados em sua máquina, além do **Git**.

### Passo a Passo

1.  **Clone o repositório:**
    ```bash
    git clone https://github.com/AndreTeixeir/hackathon-one-sentiment-api.git
    cd hackathon-one-sentiment-api
    ```

2.  **Suba os containers:**
    ```bash
    docker-compose up -d --build
    ```

3.  **Acesse os serviços:**
    *   **Página inicial (no navegador):** `http://localhost:8080/`, servida a partir de `backend/sentiment-backend/src/main/resources/static/index.html`
    *   **DS Service Health:** `http://localhost:8000/health`

## 🔌 Endpoints

| Método | Endpoint | Descrição |
| :--- | :--- | :--- |
| `POST` | `/api/v1/sentiment` | Analisa um texto avulso e retorna o sentimento (Positivo ou Negativo) com a probabilidade. |
| `POST` | `/api/v1/sentiment/batch` | Analisa uma lista de textos de uma vez. |
| `GET` | `/api/v1/stats` | Estatísticas agregadas de todas as análises já feitas. |
| `GET` | `/api/v1/health` | Saúde da aplicação, do microserviço de ML e do banco. Responde `200` com `status` `UP` (modelo real carregado e banco respondendo) ou `DEGRADED` (microserviço de ML em modo de fallback), e `503` com `DOWN` quando o microserviço de ML ou o banco não respondem. |

> Para a lista completa (incluindo schemas de request/response), consulte a documentação Swagger na URL de demonstração.

## 🔒 Limites e acesso pelo navegador

*   **Tamanho do texto:** o campo `text` aceita de 3 a 2.000 caracteres, no envio simples e em cada item do lote (`/api/v1/sentiment/batch`, até 100 textos por requisição). O mínimo de 3 é contado sem os espaços do início e do fim (`"  a"` é recusado); o máximo de 2.000 conta o texto como foi enviado. Fora desse intervalo, a API responde `400`.
*   **Requisição inválida:** rota inexistente responde `404`; método HTTP que a rota não aceita, `405`, com o cabeçalho `Allow`; corpo ausente ou JSON malformado, `400`; corpo enviado com `Content-Type` que não é JSON (por exemplo, `text/plain`), `415`. A resposta traz `status`, `error`, `message` e `path`, sem detalhe interno.
*   **CORS:** chamadas feitas por navegador só são aceitas das origens `https://sentiment.andreteixeira.dev.br` e `http://localhost:8080`, sem credenciais e com os métodos `GET` e `POST`. Outras origens recebem `403`. A lista fica em `app.cors.allowed-origins`, no `application.yml`. Requisições que não vêm de um navegador (por exemplo, `curl`) e as do próprio frontend servido pelo Spring (mesma origem) não são afetadas.

## 🔄 Integração Contínua

O workflow `.github/workflows/ci.yml` roda a cada push e nos pull requests para a `main`, com quatro jobs: `backend` executa `mvn test` com o JDK 17, incluindo um teste ponta a ponta com Postgres e a imagem do `ds-service` via Testcontainers; `ds-service` executa `pytest` com o Python 3.11; `e2e-frontend` sobe o `ds-service` e o backend e roda os testes Playwright de `e2e/` no Chromium; e `security-scan` varre as dependências do `pom.xml` e do `ds-service/requirements.txt` com o OSV-Scanner e as imagens Docker do backend e do `ds-service` com o Trivy (severidades HIGH e CRITICAL). A varredura de segurança informa o resultado e não reprova o pipeline: as vulnerabilidades encontradas ficam no log do job; o job falha se o OSV-Scanner não conseguir concluir a varredura.

## 📂 Estrutura do Projeto

*   `/backend/sentiment-backend`: Código fonte da API principal em Java/Spring Boot (o frontend estático também mora aqui, em `src/main/resources/static/`).
*   `/ds-service`: Microserviço Python de Machine Learning (FastAPI).
*   `/datascience`: Notebooks (Jupyter) de treino do modelo e datasets.
*   `/docs`: Documentação técnica atual (ADRs, model card, deploy e revisão técnica), com o índice em `docs/README-docs.md` e o desenho inicial do hackathon em `docs/proposta-inicial/`.
*   `/scripts`: Scripts de automação para deploy na OCI.

## 👥 Equipe

| Participante | Contribuição | LinkedIn |
| :--- | :--- | :--- |
| **Eiky Oliveira Albuquerque** | Data Science: treino e serialização do modelo e a primeira API FastAPI, em `datascience/` | [Perfil LinkedIn](https://www.linkedin.com/in/eikyalbuquerque) |
| **Brena Stephany Chagas Paula** | Data Science, com os notebooks 1 e 2 e a organização dos notebooks e do dataset, e a documentação do projeto | [Perfil LinkedIn](https://www.linkedin.com/in/brena-stephany) |
| **Luiz Carlos Tannous Del Nero** | arquitetura do projeto | [Perfil LinkedIn](https://www.linkedin.com/in/luiz-carlos-tannous-del-nero-b44166255) |
| **Letícia de Almeida Ferreira** | Data Science | [Perfil LinkedIn](https://linkedin.com/in/leticia-de-almeida-ferreira-18086a180) |
| **André Teixeira** | backend Spring Boot, `ds-service` (a API Python que serve o modelo), contratos, CI, deploy na OCI e a correção de setembro de 2026 que pôs o modelo treinado em produção | [Perfil LinkedIn](https://www.linkedin.com/in/andreteixeir) |

Os notebooks 1 e 2 da Brena aparecem no histórico do Git com o usuário GuilhermeRafaell, porque foram enviados de outro computador.

## 📄 Licença

Este projeto está sob a licença [MIT](https://opensource.org/licenses/MIT).
