# Handoff (estado para continuar em outra sessão)

Atualizado em: 28/11/2026, durante o CP7.

## Estado dos checkpoints

| CP | Estado |
| --- | --- |
| CP0 Diagnóstico + API HTTP | concluído, PR #1 (`5fe7119`) |
| CP1 Plano | concluído (`docs/plano.md`), revisado |
| CP2/CP3 Pipeline e gate | concluído, PR #2 (`4990ec8`) |
| CP4 Triagem | concluído (`docs/triagem.md`), revisada pelo advogado do diabo |
| CP5 Demonstrações | concluído: bloqueio 46198982938; ciclo 46199964054 → 46200523877; falha simulada 46202562375 (PR #3 fechado); digests PR #4 (`edc89f8`) |
| CP6 Relatório + ZIP | `entrega/relatorio-devsecops.pdf`, `entrega/ine5429-devsecops-pipeline.zip`, branch `cp7-entrega` |
| CP7 Auditoria | em andamento |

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

1. Auditoria final com 6 subagentes (5 critérios + entrega/IA); corrigir apontamentos.
2. Regerar PDF (`cd entrega/relatorio && latexmk -pdf relatorio.tex`, copiar para `entrega/relatorio-devsecops.pdf`) e ZIP (`entrega/montar_zip.sh a6d95f5 9baecec`).
3. PR #5 (`cp7-entrega`) com docs e entrega; merge com o gate verde.
4. Bea: revisar o PDF (preencher matrícula na capa, se quiser), revisar `docs/uso-de-ia.md` e enviar no Moodle até 01/12 23:59.
