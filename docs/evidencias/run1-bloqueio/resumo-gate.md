## Security gate: **REPROVADO**

| Categoria | Ferramenta | Estado | Bloquear | Investigar | Liberado | Exceções |
| --- | --- | --- | --- | --- | --- | --- |
| secrets | gitleaks 8.30.1 | **BLOQUEADO** | 2 | 0 | 1 | 1 |
| sca | trivy 0.76.2 | **BLOQUEADO** | 52 | 54 | 396 | 0 |
| sast | semgrep 1.185.0 (p/java, p/python, p/owasp-top-ten, .semgrep/regras-projeto.yml) | **BLOQUEADO** | 2 | 0 | 0 | 0 |
| iac | checkov 3.4.5; kics 2.2.1 | **FALHA_DE_ANALISE** | 0 | 0 | 0 | 0 |
| dast | zap 2.17.0 | **BLOQUEADO** | 1 | 16 | 46 | 0 |

### secrets: achados bloqueantes
| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| generic-api-key | `13b8a453bedc4aa93f19556452af030d07fb90f9:security-exceptions.yml:generic-api-key:9` | ALTA | todo segredo detectado bloqueia |
| generic-api-key | `99ce2c2a3b76bd21deab54732b8d91a886641251:docs/diagnostico.md:generic-api-key:44` | ALTA | todo segredo detectado bloqueia |

<details><summary>secrets: cobertura</summary>

- commits_varridos: 40
- commits_no_historico: 43

</details>

### sca: achados bloqueantes
| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| CVE-2026-68494 | `api:com.fasterxml.jackson.core:jackson-core@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-89407 | `api:com.fasterxml.jackson.core:jackson-core@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-89425 | `api:com.fasterxml.jackson.core:jackson-core@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-54512 | `api:com.fasterxml.jackson.core:jackson-databind@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-54513 | `api:com.fasterxml.jackson.core:jackson-databind@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-68497 | `api:com.fasterxml.jackson.core:jackson-databind@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-91776 | `api:com.fasterxml.jackson.core:jackson-databind@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-91777 | `api:com.fasterxml.jackson.core:jackson-databind@2.17.2` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-40984 | `api:io.micrometer:micrometer-core@1.13.6` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-24813 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | CVE no catálogo CISA KEV (exploração conhecida) |
| CVE-2026-41293 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-43512 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-43515 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-55276 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-65182 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-65905 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-68525 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2024-50379 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2024-56337 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-48988 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-48989 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-52520 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-53506 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-55752 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-24734 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-24880 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-34483 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-34487 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-41284 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-42498 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-43513 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-53404 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-55957 | `api:org.apache.tomcat.embed:tomcat-embed-core@10.1.31` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-14813 | `api:org.bouncycastle:bcprov-jdk18on@1.78.1` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-8763 | `api:org.bouncycastle:bcprov-jdk18on@1.78.1` | CRITICAL | biblioteca de runtime CRITICAL com correção disponível |
| CVE-2026-13506 | `api:org.bouncycastle:bcprov-jdk18on@1.78.1` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-5598 | `api:org.bouncycastle:bcprov-jdk18on@1.78.1` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2025-49146 | `api:org.postgresql:postgresql@42.7.4` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-42198 | `api:org.postgresql:postgresql@42.7.4` | HIGH | biblioteca de runtime HIGH com correção disponível |
| CVE-2026-54291 | `api:org.postgresql:postgresql@42.7.4` | HIGH | biblioteca de runtime HIGH com correção disponível |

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
- pacotes_api: 232
- pacotes_ia: 117

</details>

### sast: achados bloqueantes
| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| semgrep.desserializacao-pickle-sem-verificacao-de-integridade | `demo-ia/api.py` | WARNING | WARNING em código exposto por HTTP |
| semgrep.pydantic-str-sem-limite-de-tamanho | `demo-ia/api.py` | WARNING | WARNING em código exposto por HTTP |

<details><summary>sast: cobertura</summary>

- arquivos_escaneados: 50
- regras_executadas: 220

</details>

### iac: falha de análise
- kics: código de saída 126 indica erro de execução (aceitos: [0, 20, 30, 40, 50, 60])

### dast: achados bloqueantes
| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| 40042 | `api:GET /actuator/health` | Medium (Medium) | Spring Actuator exposto (pode vazar env/heapdump/credenciais) |

<details><summary>dast: 16 a investigar</summary>

| Regra | Alvo | Severidade | Motivo |
| --- | --- | --- | --- |
| 90004 | `api:GET /atos/{id}` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:GET /serventias/{id}` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:GET /v3/api-docs` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:POST /atos` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 90004 | `api:POST /serventias` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
| 10021 | `api:GET /atos/{id}` | Low (Medium) | risco baixo/médio fora da lista de bloqueio |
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
- ia POST /classificar: 128 req, 128 com 2xx

</details>

Integridade dos controles (SHA-256):
- `security-policy.yml`: `cfafb4d7b1843900b57c7395572796fa7ee748a80b0ed9e8592b44923944a7e5`
- `security-exceptions.yml`: `570e1296d25bace8adb2126c684c65b7f1c627a0ebac7825e65a38a5ee3b30cf`
- `security_gate.py`: `c68c649febcc499103ac486690a243f07bc8af9e935454010af3f8ed6ed6cce4`
- `security_gate.py`: `c68c649febcc499103ac486690a243f07bc8af9e935454010af3f8ed6ed6cce4`
