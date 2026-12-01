# Evidências

Resumos selecionados das execuções usadas no relatório. Os relatórios brutos de cada ferramenta (JSON, SARIF, HTML, SBOM) ficam como artefatos das execuções no GitHub Actions (retenção de 30 dias) e não são versionados, para não poluir o histórico (ver achado S-03 da triagem).

| Pasta | Execução | Commit | O que mostra |
| --- | --- | --- | --- |
| `cp0/` | local | `cp0-api-http` | fluxo HTTP via docker compose e saída dos testes (26 → 28) |
| `run1-bloqueio/` | 46198982938 | `271008e` | primeira execução: gate REPROVADO pela política; IaC em `FALHA_DE_ANALISE` real (KICS saiu com 126) |
| `ciclo-vermelho/` | 46199964054 | `a6d95f5` | ciclo, antes: único bloqueio `CKV_DOCKER_3` em `demo-ia/Dockerfile` |
| `ciclo-verde/` | 46200523877 | `9baecec` | ciclo, depois: gate APROVADO, mesmos SHA-256 da política; `CKV_DOCKER_3` PASSED; uid 10001 nos containers (verificação local) |
| `dast/` | 46200523877 | `9baecec` | alcance do ZAP por método, caminho e status; seed; resumo dos alertas |
| `secrets/`, `sast/` | 46200523877 | `9baecec` | status do Gitleaks (commits varridos) e resumo do Semgrep (regras e arquivos) |
| `falha-simulada/` | 46202562375 | PR #3 | simulação controlada (DAST sem alvo): `FALHA_DE_ANALISE`, PR fechado sem merge |
| `final/` | 46206814212 | `e5fe312` | versão final no `master`: gate APROVADO, alcance do DAST e resumos dos SBOMs |

As pastas abaixo registram demonstrações complementares que não são citadas no relatório.

| Pasta | Execução | Commit | O que mostra |
| --- | --- | --- | --- |
| `trava-controles/` | 46204246842 | PR #5 sem rótulo | trava: PR que altera arquivos de controle sem o rótulo `revisao-de-controles` é reprovado |
| `regressao-simulada/` | 46205969499 | PR #6 | simulação controlada: `ia` com `user: "0:0"` no compose; IaC aprovado, gate REPROVADO por `container-root-em-execucao`; PR fechado sem merge |

Links: `https://github.com/beatriz-repette/ine5429-devsecops/actions/runs/<execução>` (repositório público).
