# Progresso

## CP0 — Diagnóstico e adaptação HTTP (28/11/2026)

Os cinco requisitos do §2 foram conferidos no código (`docs/diagnostico.md`). O único requisito parcial era o da API HTTP com fluxo funcional, porque o fluxo que grava no banco só rodava pela CLI. A adaptação mínima expôs o `AtoSubmissionService` por HTTP (`POST /atos`, `GET /atos/{id}`, `GET /atos/{id}/verificacao`, mais `POST/GET /serventias`), publicou a especificação OpenAPI em `/v3/api-docs` e criou o serviço `api` no compose, com healthcheck. O fluxo foi exercido via `docker compose` (`docs/evidencias/cp0/fluxo-http.txt`) e os 28 testes passam (26 originais + 2 novos).

Decisões: springdoc na variante sem Swagger UI, para não ampliar a superfície; jar executável com classificador `exec`, para não quebrar o módulo `benchmark`; porta da API publicada só em `127.0.0.1`. A varredura local do Gitleaks no histórico achou só um falso positivo (`generic-api-key` casando com `X509Certificate`), então não houve motivo para parar.

Pendências: revisão do CP0 por subagente; merge do PR.
