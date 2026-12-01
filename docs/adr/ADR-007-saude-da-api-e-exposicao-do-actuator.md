# ADR-007 – Saúde da API e exposição do Actuator

**Projeto:** Hackathon One Sentiment API  
**Versão do documento:** 1.0  
**Data:** 30/11/2026
**Status:** Aprovado  
**Escopo:** O que `GET /api/v1/health` informa e com qual código HTTP, e quais endpoints do Actuator ficam expostos

---

## 1. Contexto

Dois endpoints tratam da saúde da aplicação, e os dois tinham problemas:

- **`/api/v1/health` respondia sempre 200 com `status: UP`.** O `HealthController` consultava o `ds-service` só para montar o bloco `dependencies.ds-service`: com o `ds-service` fora do ar ou em modo de fallback, a resposta continuava 200 e `UP`. O banco não era consultado.
- **O Actuator expunha mais do que o necessário.** O `application.yml` expunha `health`, `info` e `metrics`, com `show-details: always`. O `/actuator/health` mostrava os detalhes do banco (produto e consulta de validação) e do disco (caminho, espaço total e livre), e o `/actuator/metrics` listava as métricas da aplicação.

## 2. Problema

Como fazer o `/api/v1/health` dizer se a API classifica com o modelo real, com o fallback ou não funciona, e como reduzir o que o Actuator expõe.

Restrição: o healthcheck do contêiner do backend (`docker-compose.yml` e `backend/sentiment-backend/Dockerfile`) usa o `/actuator/health` e olha só o código HTTP.

## 3. Decisão

### 3.1. Três estados em `/api/v1/health`

| `status` | HTTP | Situação |
| :--- | :--- | :--- |
| `UP` | 200 | `ds-service` com o modelo real (`mode` igual a `model` e `model_loaded` verdadeiro) e banco respondendo |
| `DEGRADED` | 200 | `ds-service` em modo de fallback e banco respondendo |
| `DOWN` | 503 | `ds-service` inacessível ou banco inacessível |

O corpo mantém `status`, `service` e `dependencies`, e o bloco `dependencies.ds-service` não muda. Entra `dependencies.database`, só com `status` (`UP` ou `DOWN`), sem endereço, usuário, produto ou versão do banco.

A consulta ao banco tem tempo limite de 2 segundos no total, incluindo a espera por uma conexão do pool. Falha ou tempo esgotado viram `DOWN`, e o detalhe do erro fica só no log.

`DEGRADED` responde 200 porque, nesse modo, a API continua classificando e gravando: o fallback heurístico do `ds-service` é uma degradação prevista e sinalizada (ADR-004).

### 3.2. Só o `health` do Actuator exposto, sem detalhes

`management.endpoints.web.exposure.include: health` e `management.endpoint.health.show-details: never`. O `/actuator/health` responde só com o `status`; `/actuator/info` e `/actuator/metrics` respondem 404.

## 4. Alternativas consideradas

### 4.1. `DEGRADED` com 503

**Não escolhida:** trataria como indisponível uma API que atende. O modo de fallback fica visível no `status` e em `dependencies.ds-service.mode`.

### 4.2. Levar o estado do `ds-service` para o `/actuator/health`

**Não escolhida:** o healthcheck do contêiner do backend usa esse endpoint, e uma queda do `ds-service` passaria a marcar o contêiner do backend como `unhealthy`.

### 4.3. Manter `info` e `metrics` expostos

**Não escolhida:** a aplicação não tem autenticação, e nenhum script ou documento do projeto consulta esses dois endpoints.

## 5. Impactos da decisão

- `HealthController` e `DatabaseHealthChecker`, com testes em `SentimentApiIntegrationTest`.
- `application.yml` (Actuator), com testes em `ActuatorExposicaoTest`.
- Página inicial (`static/index.html`): o link "Health Check" aponta para `/api/v1/health`.

## 6. Consequências

- O healthcheck dos contêineres continua no `/actuator/health`. O código HTTP desse endpoint não muda; só o corpo perde os detalhes.
- Quem consulta `/api/v1/health` passa a receber 503 quando o `ds-service` ou o banco caem. Um monitor que olhe só o código HTTP passa a acusar essas quedas.
- O passo do CI que espera a aplicação subir (`curl -sf` em `/api/v1/health`, até 60 tentativas) só encerra a espera antes da última tentativa quando o `ds-service` e o banco respondem.
- Cada chamada a `/api/v1/health` consulta o banco, com até 2 segundos de espera.

## 7. Quando revisitar esta decisão

- Se a API ganhar outra dependência obrigatória: ela entra no cálculo do `status`.
- Se o projeto passar a coletar métricas: expor `metrics` com acesso restrito.
