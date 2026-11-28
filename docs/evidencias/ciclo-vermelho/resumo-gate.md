## Security gate: **REPROVADO**

| Categoria | Ferramenta | Estado | Bloquear | Investigar | Liberado | Exceções |
| --- | --- | --- | --- | --- | --- | --- |
| secrets | gitleaks 8.30.1 | **APROVADO** | 0 | 0 | 3 | 3 |
| sca | trivy 0.76.2 | **APROVADO** | 0 | 54 | 348 | 2 |
| sast | semgrep 1.185.0 (p/java, p/python, p/owasp-top-ten, .semgrep/regras-projeto.yml) | **APROVADO** | 0 | 0 | 0 | 0 |
| iac | checkov 3.4.5; kics 2.2.1 | **BLOQUEADO** | 1 | 11 | 1 | 1 |
| dast | zap 2.17.0 | **APROVADO** | 0 | 16 | 48 | 1 |

<details><summary>secrets: cobertura</summary>

- commits_varridos: 47
- commits_no_historico: 50

</details>

<details><summary>sca: 54 a investigar</summary>

| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| CVE-2026-76642 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-54369 | `ia:libacl1@2.3.2-2+b1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2025-69720 | `ia:libncursesw6@6.5+20250216-2` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:libsmartcols1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:libsmartcols1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:libsmartcols1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:libsmartcols1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-119373 | `ia:libsqlite3-0@3.46.1-7+deb13u2` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-119374 | `ia:libsqlite3-0@3.46.1-7+deb13u2` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-119379 | `ia:libsqlite3-0@3.46.1-7+deb13u2` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-107494 | `ia:libssl3t64@3.5.9-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-124709 | `ia:libssl3t64@3.5.9-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-16742 | `ia:libsystemd0@257.13-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2025-69720 | `ia:libtinfo6@6.5+20250216-2` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-16742 | `ia:libudev1@257.13-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:libuuid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:libuuid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:libuuid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:libuuid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-124851 | `ia:libzstd1@1.5.7+dfsg-1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:login@1:4.16.0-2+really2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:login@1:4.16.0-2+really2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:login@1:4.16.0-2+really2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:login@1:4.16.0-2+really2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:mount@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:mount@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:mount@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:mount@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2025-69720 | `ia:ncurses-base@6.5+20250216-2` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2025-69720 | `ia:ncurses-bin@6.5+20250216-2` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-107494 | `ia:openssl@3.5.9-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-124709 | `ia:openssl@3.5.9-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-107494 | `ia:openssl-provider-legacy@3.5.9-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-124709 | `ia:openssl-provider-legacy@3.5.9-1~deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-9538 | `ia:perl-base@5.40.1-6+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:util-linux@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:util-linux@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:util-linux@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:util-linux@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |

</details>

<details><summary>sca: cobertura</summary>

- enriquecimento_kev_epss: ok
- pacotes_api: 230
- pacotes_ia: 111

</details>

<details><summary>sast: cobertura</summary>

- arquivos_escaneados: 50
- regras_executadas: 220

</details>

### iac: achados bloqueantes
| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| CKV_DOCKER_3 | `demo-ia/Dockerfile` | n/d (Checkov OSS) | container sem usuário dedicado roda como root |

<details><summary>iac: 11 a investigar</summary>

| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| CKV_DOCKER_2 | `docker/Dockerfile` | n/d (Checkov OSS) | sem HEALTHCHECK: afeta disponibilidade, não confidencialidade |
| CKV_DOCKER_2 | `demo-ia/Dockerfile` | n/d (Checkov OSS) | sem HEALTHCHECK: afeta disponibilidade, não confidencialidade |
| ce76b7d0-9e77-464d-b86f-c5c48e03e22d | `docker-compose.yml#services.graficos` | MEDIUM | query fora da lista de bloqueio |
| ce76b7d0-9e77-464d-b86f-c5c48e03e22d | `docker-compose.yml#services.postgres` | MEDIUM | query fora da lista de bloqueio |
| ce76b7d0-9e77-464d-b86f-c5c48e03e22d | `docker-compose.yml#services.app` | MEDIUM | query fora da lista de bloqueio |
| 698ed579-b239-4f8f-a388-baa4bcb13ef8 | `docker-compose.yml#services.graficos` | MEDIUM | query fora da lista de bloqueio |
| 698ed579-b239-4f8f-a388-baa4bcb13ef8 | `docker-compose.yml#services.api` | MEDIUM | query fora da lista de bloqueio |
| 698ed579-b239-4f8f-a388-baa4bcb13ef8 | `docker-compose.yml#services.app` | MEDIUM | query fora da lista de bloqueio |
| 610e266e-6c12-4bca-9925-1ed0cd29742b | `docker-compose.yml#services.app` | MEDIUM | query fora da lista de bloqueio |
| 610e266e-6c12-4bca-9925-1ed0cd29742b | `docker-compose.yml#services.graficos` | MEDIUM | query fora da lista de bloqueio |
| 610e266e-6c12-4bca-9925-1ed0cd29742b | `docker-compose.yml#services.postgres` | MEDIUM | query fora da lista de bloqueio |

</details>

<details><summary>iac: cobertura</summary>

- checkov_checks_por_framework: {'dockerfile': 143, 'github_actions': 176}
- kics_arquivos: 1

</details>

<details><summary>dast: 16 a investigar</summary>

| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| 90004 | `api:GET /atos/{id}/verificacao` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:GET /serventias/{id}` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:GET /v3/api-docs` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:POST /atos` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:POST /serventias` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `api:GET /atos/{id}/verificacao` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `api:GET /serventias/{id}` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `api:GET /v3/api-docs` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `api:POST /atos` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `api:POST /serventias` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `ia:GET /health` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `ia:GET /openapi.json` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `ia:POST /classificar` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `ia:GET /health` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `ia:GET /openapi.json` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `ia:POST /classificar` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |

</details>

<details><summary>dast: cobertura</summary>

- api_mensagens: 1930
- api_urls: 42
- api POST /atos: 1326 req, 241 com 2xx
- api GET /atos/{id}: 2 req, 1 com 2xx
- api GET /atos/{id}/verificacao: 2 req, 1 com 2xx
- ia_mensagens: 184
- ia_urls: 30
- ia POST /classificar: 128 req, 127 com 2xx

</details>

Integridade dos controles (SHA-256):
- `security-policy.yml`: `cfafb4d7b1843900b57c7395572796fa7ee748a80b0ed9e8592b44923944a7e5`
- `security-exceptions.yml`: `c5080337462bced2ba0e3ad5d7e5d7ac82d29520b5e6fee4f2d0fef9f27b8ad8`
- `security_gate.py`: `ca124f7dee9556ec4c8498c885af65f60423a2db7b46fe3ce31da7053202ba49`
