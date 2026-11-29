## Security gate: **REPROVADO**

| Categoria | Ferramenta | Estado | Bloquear | Investigar | Liberado | Exceções |
| --- | --- | --- | --- | --- | --- | --- |
| secrets | gitleaks 8.30.1 | **APROVADO** | 0 | 0 | 9 | 9 |
| sca | trivy 0.76.2 | **APROVADO** | 0 | 69 | 333 | 2 |
| sast | semgrep 1.185.0 (p/java, p/python, p/owasp-top-ten, .semgrep/regras-projeto.yml) | **APROVADO** | 0 | 0 | 0 | 0 |
| iac | checkov 3.4.5; kics 2.2.1 | **APROVADO** | 0 | 11 | 0 | 0 |
| dast | zap 2.17.0 | **BLOQUEADO** | 1 | 7 | 23 | 0 |
### dast: achados bloqueantes
| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| container-root-em-execucao | `ia` | ALTA | regressão do ciclo CKV_DOCKER_3: container exposto rodando como root |
