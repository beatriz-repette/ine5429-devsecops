# poc-otc-ref

Prova de conceito do componente criptográfico e de IA do **Registro Eletrônico
Federado (REF)** para o Registro Civil das Pessoas Naturais brasileiro,
desenvolvida na disciplina **INE5448** (UFSC), sob orientação de Gustavo
Zambonin (LabREC/UFSC).

A PoC segue o modelo de Certificados de Uso Único de Mayr et al.
([arXiv:2208.03951v2](https://arxiv.org/abs/2208.03951)) e os requisitos de
rastreabilidade individual do Provimento n.º 213/2026 do CNJ.

---

## Visão geral

O sistema tem três partes que se integram em um fluxo único:

1. **Emissão de OTC** (`ac-otc`) — cada ato registral recebe um certificado X.509
   distinto, com a extensão crítica `OneTimeCertificateHash` que vincula o
   certificado ao hash SHA-256 do documento. A chave privada Ed25519 é descartada
   após o uso, o que dispensa revogação (CRL/OCSP) e custódia de longo prazo.

2. **Banco imutável** (`ref-core`) — PostgreSQL com imutabilidade garantida por
   *triggers* (bloqueio de `UPDATE`/`DELETE`) e uma cadeia de hash de auditoria
   por serventia, verificável de forma independente em Java e em SQL.

3. **Classificação de risco por IA** (`demo-ia`) — classificador de averbações em
   texto livre (trivial, procedural, substantiva legítima, suspeita), que dá o
   "aval" de risco antes do registro. Atua como camada complementar ao OTC.

A **demo integrada** roda passo a passo com pausas explicativas. Dois fluxos
possíveis:

- **Com averbação:** IA classifica o texto → ato registrado com OTC → averbação
  vinculada ao ato → trilha de auditoria.
- **Sem averbação:** ato registrado com OTC → trilha de auditoria (IA não entra
  no fluxo, pois a classificação de risco é exclusiva de averbações).

---

## Arquitetura

```
                 ┌─────────────┐        ┌─────────────────────────┐
   submissão     │   ref-core  │  HTTP  │   demo-ia (FastAPI)     │
   de ato  ─────▶│  (Spring)   │───────▶│   classificador v3      │
                 │             │        │   POST /classificar     │
                 └──────┬──────┘        └─────────────────────────┘
                        │ usa (biblioteca Maven)
                 ┌──────▼──────┐        ┌─────────────┐
                 │   ac-otc    │        │  PostgreSQL │
                 │ (emissor    │        │  (imutável, │
                 │  de OTC)    │        │   Flyway)   │
                 └─────────────┘        └─────────────┘
```

---

## Como rodar

> Pré-requisito: **apenas Docker**. Java, Maven, SoftHSM2 e Python ficam todos
> dentro das imagens.

```bash
make demo        # ato de nascimento, sem averbação
make benchmark   # benchmark criptográfico completo + gráficos
```

A demo aceita três parâmetros opcionais:

| Parâmetro    | Descrição                                              | Padrão        |
|--------------|--------------------------------------------------------|---------------|
| `TEXTO`      | Texto da averbação (ativa a classificação por IA)      | _(sem averbação)_ |
| `TIPO`       | Tipo do ato registral                                  | `NASCIMENTO`  |
| `INTERATIVO` | Pausa entre passos aguardando ENTER                    | `true`        |

Valores aceitos para `TIPO`: `NASCIMENTO`, `CASAMENTO`, `OBITO`,
`RECONHECIMENTO_FILIACAO`, `ADOCAO`.

```bash
# averbação suspeita num ato de nascimento
make demo TEXTO="Altera de Carlos para Beatriz."

# averbação trivial num ato de óbito
make demo TIPO=OBITO TEXTO="Retifica o prenome de João para João, erro material."

# ato de casamento sem averbação (sem IA)
make demo TIPO=CASAMENTO

# sem pausas (útil para testes ou gravação)
make demo TEXTO="Altera de Carlos para Beatriz." INTERATIVO=false
```

Outros atalhos: `make up` / `make down` (infra), `make graficos`, `make logs`.
Detalhes de execução em [`DOCKER.md`](DOCKER.md).

---

## Stack

| Componente      | Versão / Tecnologia          |
|-----------------|------------------------------|
| Linguagem       | Java 21, Python 3.12         |
| Aplicação       | Spring Boot 3.3.5            |
| Criptografia    | Bouncy Castle 1.78.1 (Ed25519) |
| Banco           | PostgreSQL 16 + Flyway       |
| HSM simulado    | SoftHSM2 (PKCS#11)           |
| IA              | scikit-learn (TF-IDF + Random Forest) |
| Orquestração    | Docker Compose               |

---

## Resultados

Medições e avaliação completas no
[relatório final](relatorio/relatorio-final.pdf). Destaques:

- **Criptografia:** a geração de chave Ed25519 (≈35 µs) é cerca de quatro ordens
  de grandeza mais barata que a do RSA-3072 (≈404 ms), o que torna a emissão de
  um OTC por ato praticável em cartório.
- **Fluxo com persistência:** ≈3,25 ms por ato (≈308 atos/s) — dominado pelo
  banco, não pela criptografia.
- **Classificador (v3):** acurácia de 99,2%, F1 macro 0,99 e recall de 100% na
  classe de maior risco no conjunto de teste.

---

## Estrutura do repositório

```
poc-otc-ref/
├── ac-otc/           emissor de OTCs (X.509 + Bouncy Castle)
├── ref-core/         banco imutável + submissão de atos (Spring Boot)
│   └── src/main/resources/db/migration/   V001–V006 (Flyway)
├── benchmark/        BenchmarkRunner, P3DatabaseBenchmark, DemoIntegrada
│   └── resultados/   benchmark_results.json + gráficos
├── demo-ia/          serviço FastAPI + modelo v3 (snapshot)
├── docker/           Dockerfile e entrypoint da imagem app
├── relatorio/        relatório final (LaTeX + PDF)
├── docker-compose.yml
├── Makefile
└── DOCKER.md
```

O pipeline de treino do classificador fica fora deste repositório, em `../ia/`;
o modelo treinado (`classificador_v3.joblib`) é versionado aqui como snapshot da
demo.

---

## Contexto acadêmico

- **Disciplina:** INE5448 — Tópicos Especiais em Aplicações Tecnológicas I (UFSC)
- **Tutor:** Gustavo Zambonin (LabREC/UFSC)
- **Referência:** Mayr, Zambonin, Schardong, Custódio. *One-Time Certificates for
  Reliable and Secure Document Signing*. arXiv:2208.03951v2, 2024.
