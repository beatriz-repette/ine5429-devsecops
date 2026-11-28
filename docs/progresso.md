# Progresso

## CP0 — Diagnóstico e adaptação HTTP (28/11/2026)

Os cinco requisitos do §2 foram conferidos no código (`docs/diagnostico.md`). O único requisito parcial era o da API HTTP com fluxo funcional, porque o fluxo que grava no banco só rodava pela CLI. A adaptação mínima expôs o `AtoSubmissionService` por HTTP (`POST /atos`, `GET /atos/{id}`, `GET /atos/{id}/verificacao`, mais `POST/GET /serventias`), publicou a especificação OpenAPI em `/v3/api-docs` e criou o serviço `api` no compose, com healthcheck. O fluxo foi exercido via `docker compose` (`docs/evidencias/cp0/fluxo-http.txt`) e os 28 testes passam (26 originais + 2 novos).

Decisões: springdoc na variante sem Swagger UI, para não ampliar a superfície; jar executável com classificador `exec`, para não quebrar o módulo `benchmark`; porta da API publicada só em `127.0.0.1`. A varredura local do Gitleaks no histórico achou só um falso positivo (`generic-api-key` casando com `X509Certificate`), então não houve motivo para parar.

Pendências: revisão do CP0 por subagente; merge do PR.

## CP1 — Plano (28/11/2026)

`docs/plano.md` define as ferramentas por categoria (Gitleaks, Trivy em imagens, Semgrep com regras locais, Checkov + KICS, ZAP API scan), o gate centralizado e *fail closed* e os casos das demonstrações. Antes de escrever o plano, rodei cada scanner localmente; isso mostrou o 429 do Maven Central no `trivy fs` (motivo para escanear imagens) e a ausência de achados de código nos rulesets públicos do Semgrep. A revisão por subagente pediu cobertura mínima no SAST, DAST com respostas 2xx no fluxo, hashes da política no resumo e queries do KICS explícitas; tudo foi incorporado (seção 6 do plano). A simulação de falha passou de `workflow_dispatch` para PR rotulado, porque entradas manuais violariam o `CKV_GHA_7`, que está na lista de bloqueio.

## CP2/CP3 — Pipeline e gate (28/11/2026, PR #2)

Workflow `.github/workflows/devsecops.yml` com sete jobs; gate em `scripts/security_gate.py` com 30 testes pytest. No teste local do DAST, o ZAP só recebia 400 em `POST /atos`; exemplos válidos na OpenAPI e um *replacer* do ZAP com os IDs do *seed* levaram a 241 respostas 201.

Execução 1 (`46198982938`, commit `271008e`): gate **REPROVADO**. Bloqueios em secrets (2 falsos positivos gerados pela minha própria documentação), SCA (52), SAST (2, regras locais em `demo-ia/api.py`) e DAST (1, Actuator); IaC em `FALHA_DE_ANALISE` porque o KICS saiu com 126 (flag inexistente). Evidência em `docs/evidencias/run1-bloqueio/`.

## CP4 — Triagem (28/11/2026)

`docs/triagem.md` classifica 31 achados. Correções feitas em commits no PR #2: Spring Boot 3.5.16 e BouncyCastle 1.85 com versões forçadas de Tomcat, Postgres e Jackson; FastAPI 0.165.0; `scipy` fixado; dependências de gráficos fora da imagem da API; SHA-256 do modelo antes do `joblib.load`; limite no texto; senha do Postgres fora do compose (efêmera no CI); porta da IA em `127.0.0.1`; `cap_drop` nos serviços HTTP. Exceções EXC-001 a EXC-007.

## CP5 — Ciclo completo (28/11/2026)

Execução vermelha `46199964054` (commit `a6d95f5`): gate REPROVADO só por `CKV_DOCKER_3` em `demo-ia/Dockerfile`. Correção no commit `9baecec` (`USER 10001`). Execução verde `46200523877`: gate APROVADO, com os mesmos SHA-256 de política, exceções e gate. Detalhes em `docs/ciclo.md`.

## CP4 — Revisão "advogado do diabo" da triagem

O subagente contestou as exceções e encontrou fragilidades reais. Acatei: EXC-007 (root na imagem `app`) não se sustentava (o serviço sobe por padrão, sem `--rm`, e grava no host), então corrigi a imagem; EXC-006 (Actuator) virou correção (porta de gerenciamento 8081 em `127.0.0.1`); as senhas padrão `ref` do `application.yml` e do entrypoint foram retiradas (eram incoerentes com a correção do compose); o prazo máximo das exceções caiu de 30 para 15 dias, como na aula; as exceções do `spring-webmvc` ganharam a regra Semgrep `recurso-condicionante-de-cve-excetuada`, que bloqueia se a condição de exploração aparecer; o `grep` citado como evidência foi corrigido para `grep -E`; M-03 (sem autenticação) ganhou registro formal de aceitação com prazo. A imagem `app` fora do SCA ficou registrada como limitação.
