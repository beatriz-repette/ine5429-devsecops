# Handoff (estado para continuar em outra sessão)

Atualizado em: 28/11/2026, CP0.

## Estado dos checkpoints

| CP | Estado |
| --- | --- |
| CP0 Diagnóstico + API HTTP | Código pronto na branch `cp0-api-http`; falta revisão e merge |
| CP1 Plano | não iniciado |
| CP2 Workflow de coleta | não iniciado |
| CP3 Gate | não iniciado |
| CP4 Triagem | não iniciado |
| CP5 Demonstrações | não iniciado |
| CP6 Relatório + ZIP | não iniciado |
| CP7 Auditoria | não iniciado |

## Onde está cada coisa

- Diagnóstico: `docs/diagnostico.md`; evidências em `docs/evidencias/`.
- API nova: `ref-core/src/main/java/br/ufsc/ref/core/api/`; imagem `docker/api.Dockerfile`; serviço `api` no compose.

## Armadilhas

- A máquina local tem JDK 25 e Maven 3.8; compile em container (`maven:3.9-eclipse-temurin-21`).
- Testcontainers 1.19.8 não funciona com Docker 29 sem `api.version=1.44` em `/root/.docker-java.properties`.
- Sem `spring-boot-starter-parent`, não há `-parameters`: use `@PathVariable("id")` com nome explícito.
- Há outro container (`service-ybyra-acrl`) rodando na máquina; não mexer. A porta 8080 do host está livre.
- O Gitleaks conta 36 commits porque `cd6c9b1` só altera um PDF.
- Merge sempre com merge commit (`gh pr merge --merge`), nunca squash/rebase.
- Commits/PRs sem nenhuma atribuição a IA.

## Próximos passos

1. Revisar CP0 com subagente, corrigir e fazer merge.
2. Escrever `docs/plano.md` (CP1).
