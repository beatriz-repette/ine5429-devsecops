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
| CP6 Relatório + ZIP | `entrega/relatorio-devsecops.pdf`, `entrega/ine5429-devsecops-pipeline.zip` |
| CP7 Auditoria | concluído: 1ª rodada 85–92%, 2ª rodada 88–95%; versão final do código `e5fe312` (PR #7), execução final 46206814212 |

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
- PR que altera política, exceções, gate, testes, workflow ou `.semgrep/` precisa do rótulo `revisao-de-controles`.
- Commits/PRs sem nenhuma atribuição a IA.

## Próximos passos

1. Bea: revisar o PDF (`entrega/relatorio-devsecops.pdf`), em especial a seção 6.2 (uso de IA, acrescentar o que ela própria conferiu) e a frase sobre acesso ao repositório na seção 1.3; preencher a matrícula na capa se quiser.
2. Se mudar o `.tex`: `cd entrega/relatorio && latexmk -pdf relatorio.tex && cp relatorio.pdf ../relatorio-devsecops.pdf`; se mudar algo que vai no ZIP: `entrega/montar_zip.sh a6d95f5 9baecec`.
3. Enviar PDF e ZIP no Moodle até 01/12/2026 23:59.
