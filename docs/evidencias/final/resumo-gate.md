## Security gate: **APROVADO**

| Categoria | Ferramenta | Estado | Bloquear | Investigar | Liberado | Exceções |
| --- | --- | --- | --- | --- | --- | --- |
| secrets | gitleaks 8.30.1 | **APROVADO** | 0 | 0 | 9 | 9 |
| sca | trivy 0.76.2 | **APROVADO** | 0 | 66 | 333 | 2 |
| sast | semgrep 1.185.0 (p/java, p/python, p/owasp-top-ten, .semgrep/regras-projeto.yml) | **APROVADO** | 0 | 0 | 0 | 0 |
| iac | checkov 3.4.5; kics 2.2.1 | **APROVADO** | 0 | 11 | 0 | 0 |
| dast | zap 2.17.0 | **APROVADO** | 0 | 7 | 23 | 0 |

<details><summary>secrets: cobertura</summary>

- commits_varridos: 66
- commits_sem_merge: 65
- commits_no_historico: 70
- checkout_raso: false

</details>

<details><summary>sca: 66 a investigar</summary>

| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| CVE-2026-76642 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:bsdutils@1:2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-91094 | `ia:dpkg@1.22.22` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| CVE-2026-54369 | `ia:libacl1@2.3.2-2+b1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:libblkid1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-121758 | `ia:libc-bin@2.41-12+deb13u5` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| CVE-2026-124024 | `ia:libc-bin@2.41-12+deb13u5` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| CVE-2026-121758 | `ia:libc6@2.41-12+deb13u5` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| CVE-2026-124024 | `ia:libc6@2.41-12+deb13u5` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| CVE-2026-76642 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:liblastlog2-2@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-76642 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78408 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78409 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2026-78410 | `ia:libmount1@2.41.5-0+deb13u1` | HIGH | pacote do SO HIGH: depende da imagem base |
| CVE-2025-69720 | `ia:libncursesw6@6.5+20250216-2` | HIGH | pacote do SO HIGH: depende da imagem base |
| TEMP-0000000-402D17 | `ia:libseccomp2@2.6.0-2` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| TEMP-0000000-414660 | `ia:libseccomp2@2.6.0-2` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| TEMP-0000000-43231F | `ia:libseccomp2@2.6.0-2` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| TEMP-0000000-AE2C66 | `ia:libseccomp2@2.6.0-2` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| TEMP-0000000-ED49F3 | `ia:libseccomp2@2.6.0-2` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| TEMP-0000000-F88C7E | `ia:libseccomp2@2.6.0-2` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
| TEMP-0000000-FCA4C0 | `ia:libseccomp2@2.6.0-2` | UNKNOWN | severidade UNKNOWN: sem classificação, exige triagem manual |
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

</details>

<details><summary>sca: cobertura</summary>

- enriquecimento_kev_epss: ok (KEV 2026.11.27)
- pacotes_api: 230
- pacotes_ia: 111

</details>

<details><summary>sast: cobertura</summary>

- arquivos_escaneados: 51
- regras_executadas: 221

</details>

<details><summary>iac: 11 a investigar</summary>

| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| CKV_DOCKER_2 | `demo-ia/Dockerfile` | n/d (Checkov OSS) | sem HEALTHCHECK: afeta disponibilidade, não confidencialidade |
| CKV_DOCKER_2 | `docker/Dockerfile` | n/d (Checkov OSS) | sem HEALTHCHECK: afeta disponibilidade, não confidencialidade |
| ce76b7d0-9e77-464d-b86f-c5c48e03e22d | `docker-compose.yml#services.graficos` | MEDIUM | query fora da lista de bloqueio |
| ce76b7d0-9e77-464d-b86f-c5c48e03e22d | `docker-compose.yml#services.postgres` | MEDIUM | query fora da lista de bloqueio |
| ce76b7d0-9e77-464d-b86f-c5c48e03e22d | `docker-compose.yml#services.app` | MEDIUM | query fora da lista de bloqueio |
| 698ed579-b239-4f8f-a388-baa4bcb13ef8 | `docker-compose.yml#services.api` | MEDIUM | query fora da lista de bloqueio |
| 698ed579-b239-4f8f-a388-baa4bcb13ef8 | `docker-compose.yml#services.app` | MEDIUM | query fora da lista de bloqueio |
| 698ed579-b239-4f8f-a388-baa4bcb13ef8 | `docker-compose.yml#services.graficos` | MEDIUM | query fora da lista de bloqueio |
| 610e266e-6c12-4bca-9925-1ed0cd29742b | `docker-compose.yml#services.app` | MEDIUM | query fora da lista de bloqueio |
| 610e266e-6c12-4bca-9925-1ed0cd29742b | `docker-compose.yml#services.postgres` | MEDIUM | query fora da lista de bloqueio |
| 610e266e-6c12-4bca-9925-1ed0cd29742b | `docker-compose.yml#services.graficos` | MEDIUM | query fora da lista de bloqueio |

</details>

<details><summary>iac: cobertura</summary>

- checkov_checks_por_framework: {'dockerfile': 186, 'github_actions': 184}
- kics_arquivos: 1

</details>

<details><summary>dast: 7 a investigar</summary>

| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| 100001 | `api:GET (caminho fora da especificação)` | Low (High) | risco baixo/médio fora da lista de bloqueio |
| 100001 | `api:GET /atos/{id}` | Low (High) | risco baixo/médio fora da lista de bloqueio |
| 100001 | `api:GET /atos/{id}/verificacao` | Low (High) | risco baixo/médio fora da lista de bloqueio |
| 100001 | `api:GET /serventias/{id}` | Low (High) | risco baixo/médio fora da lista de bloqueio |
| 100001 | `api:POST (caminho fora da especificação)` | Low (High) | risco baixo/médio fora da lista de bloqueio |
| 100001 | `api:POST /atos/{id}` | Low (High) | risco baixo/médio fora da lista de bloqueio |
| 100001 | `api:POST /serventias/{id}` | Low (High) | risco baixo/médio fora da lista de bloqueio |

</details>

<details><summary>dast: cobertura</summary>

- uid_api: 10001
- uid_ia: 10001
- api_mensagens: 5639
- api_urls: 2709
- api POST /atos: 1339 req, 249 com 2xx
- api GET /atos/{id}: 330 req, 17 com 2xx
- api GET /atos/{id}/verificacao: 140 req, 21 com 2xx
- ia_mensagens: 1224
- ia_urls: 833
- ia POST /classificar: 141 req, 137 com 2xx

</details>

Integridade dos controles (SHA-256):
- `security-policy.yml`: `bddf7732e2f99097a56cdf30520fdf51906bd3df63ddcd5d509f3cb65011e316`
- `security-exceptions.yml`: `a68a082ab4f425c30ae35b25ab9864124df8b5953f98c47c7df093ebe2f87657`
- `security_gate.py`: `eb61fd7c31e463f1da4988f68af7b106583f7fab629c526018d25130fa5ddba3`
