# Pipeline DevSecOps — arquivos da entrega (INE5429, Beatriz Repette)

Este ZIP contém tudo o que o workflow invoca e o necessário para conferir a decisão de bloqueio e a correção do ciclo. Repositório (privado): `beatriz-repette/ine5429-devsecops`. O relatório em PDF, com a configuração integral no apêndice, e este ZIP bastam para a avaliação; o acesso ao repositório pode ser dado se for útil.

| Caminho | O que é |
| --- | --- |
| `.github/workflows/devsecops.yml` | workflow do GitHub Actions: jobs `secrets`, `sca`, `sast`, `iac`, `dast`, `gate-tests` e `security-gate` |
| `security-policy.yml` | política: o que bloqueia, o que é investigado e o que é liberado, por categoria |
| `security-exceptions.yml` | exceções com escopo, justificativa, evidência, risco residual, controles, responsável e prazo |
| `scripts/security_gate.py` | gate final: valida cada análise (falha operacional ≠ sem achados), aplica política e exceções |
| `tests/test_security_gate.py` | 47 testes pytest do gate (rodam no job `gate-tests`) |
| `scripts/dast_scan.sh`, `scripts/zap_hooks.py` | seed da API, ZAP API scan com replacer de IDs e exportação do alcance |
| `scripts/enriquecer_sca.py` | consulta CISA KEV e EPSS para as CVEs do Trivy |
| `scripts/escrever_status.py` | grava o `status.json` de cada job de coleta |
| `scripts/requirements-gate.txt` | dependências do gate fixadas por hash |
| `.semgrep/regras-projeto.yml` | quatro regras Semgrep locais |
| `docker-compose.yml`, `docker/*.Dockerfile`, `demo-ia/Dockerfile`, `.env.example`, `.dockerignore` | infraestrutura analisada pelo IaC e usada pelo DAST |
| `diffs/` | diff do ciclo (vermelho → verde), diff da política entre os dois commits (vazio), diff das correções da triagem e diff da adaptação HTTP (PR #1) |
| `docs/triagem.md`, `docs/ciclo.md`, `docs/plano.md`, `docs/uso-de-ia.md` | triagem completa dos achados, ciclo de correção, plano e registro de uso de IA citados no relatório |
| `docs/evidencias/` | resumos selecionados das execuções citadas no relatório (ver `docs/evidencias/LEIAME.md`) |

As imagens dos scanners são referenciadas por digest dentro do workflow e não estão incluídas.
