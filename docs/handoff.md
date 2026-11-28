# Handoff (estado para continuar em outra sessão)

Atualizado em: 28/11/2026, durante o CP5.

## Estado dos checkpoints

| CP | Estado |
| --- | --- |
| CP0 Diagnóstico + API HTTP | concluído, PR #1 integrado (`5fe7119`) |
| CP1 Plano | concluído (`docs/plano.md`), revisado |
| CP2 Workflow de coleta | no PR #2 (branch `cp2-pipeline-coleta`) |
| CP3 Gate | no PR #2; 30 testes pytest |
| CP4 Triagem | `docs/triagem.md`; revisão advogado do diabo em andamento |
| CP5 Demonstrações | bloqueio: execução 46198982938; ciclo: em andamento no PR #2 |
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
- O Gitleaks não conta merges sem diff nem `cd6c9b1` (só PDF). Não citar literalmente a assinatura de `CAKeyMaterial` em documentos: reproduz o falso positivo.
- KICS 2.2.1 não tem `--disable-full-descriptions`. O compose exige `POSTGRES_PASSWORD` (use `.env`, ver `.env.example`).
- O enunciado resumido para revisores está em scratchpad (`enunciado.md`); se sumir, reescreva a partir da mensagem original da Bea.
- Merge sempre com merge commit (`gh pr merge --merge`), nunca squash/rebase.
- Commits/PRs sem nenhuma atribuição a IA.

## Próximos passos

1. Ciclo: execução vermelha só com `CKV_DOCKER_3` em `demo-ia/Dockerfile` → commit com `USER` → execução verde → `docs/ciclo.md` → merge do PR #2 (merge commit).
2. PR de simulação de falha operacional (DAST com `DAST_URL_API` numa porta fechada), fechado sem merge.
3. Fixar imagens base por digest (I-07) em PR próprio.
4. Relatório LaTeX em `entrega/relatorio/`, ZIP, roteiro de estudo, auditoria final.
