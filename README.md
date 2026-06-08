# poc-otc-ref — PoC Registro de Eventos de Fatos (REF)

Prova de conceito do módulo de banco de dados imutável do sistema REF, desenvolvida na disciplina **INE5448** (UFSC), sob orientação de Gustavo Zambonin (LabREC/UFSC).

Referência: Mayr et al., *A Blockchain-Free Immutable Ledger for Civil Registry*, arXiv:2208.03951v2, 2024.

---

## Stack

| Componente  | Versão |
|-------------|--------|
| Java        | 21     |
| Spring Boot | 3.3.5  |
| PostgreSQL  | 16     |
| Flyway      | gerenciado pelo Spring Boot |
| Bouncy Castle | 1.78.1 |
| Testcontainers | gerenciado pelo Spring Boot |

---

## Estrutura do projeto

```
poc-otc-ref/          ← pom pai (multi-módulo)
└── ref-core/         ← módulo desta semana
    ├── src/main/
    │   ├── java/br/ufsc/ref/core/
    │   │   ├── domain/model/          ← entidades JPA
    │   │   ├── domain/repository/     ← Spring Data repositories
    │   │   └── infrastructure/util/   ← UuidV7
    │   └── resources/db/migration/    ← Flyway V001–V005
    └── src/test/                      ← testes de integração (Testcontainers)
```

---

## Como rodar os testes

> Requisito: Docker em execução.

```bash
cd ref-core
mvn verify
```

Os testes são todos de integração (`*IT.java`) e sobem um container `postgres:16-alpine` automaticamente via Testcontainers.

---

## Modelo de dados

### Diagrama ER

```mermaid
erDiagram
    serventias {
        uuid        id          PK
        varchar(6)  cns         UK
        varchar(200) nome
        varchar(100) municipio
        varchar(2)  uf
        timestamptz criado_em
    }
    pessoas {
        uuid        id          PK
        varchar(120) nome
        varchar(11) cpf         UK
        date        data_nascimento
        timestamptz criado_em
    }
    atos_registrais {
        uuid        id          PK
        uuid        serventia_id FK
        varchar(50) tipo_ato
        varchar(20) livro
        varchar(10) folha
        varchar(10) termo
        date        data_ato
        varchar(11) operador_cpf
        timestamptz criado_em
    }
    participantes_atos {
        uuid        id          PK
        uuid        ato_id      FK
        uuid        pessoa_id   FK
        varchar(50) papel
        timestamptz criado_em
    }
    averbacoes {
        uuid        id          PK
        uuid        ato_id      FK
        varchar(100) tipo_averbacao
        text        descricao
        varchar(11) operador_cpf
        date        data_averbacao
        timestamptz criado_em
    }
    trilha_auditoria {
        uuid        id          PK
        varchar(100) operacao
        varchar(11) operador_cpf
        uuid        serventia_id FK
        timestamptz timestamp_utc
        varchar(64) hash_anterior
        varchar(64) hash_atual
        varchar(50) tabela_ref
        uuid        registro_id
    }
    nin_blocos {
        uuid        id          PK
        uuid        serventia_id FK
        varchar(50) tipo_ato
        bigint      numero_inicio
        bigint      numero_fim
        timestamptz alocado_em
    }

    serventias    ||--o{ atos_registrais   : "registra"
    serventias    ||--o{ trilha_auditoria  : "auditada em"
    serventias    ||--o{ nin_blocos        : "possui blocos"
    atos_registrais ||--o{ participantes_atos : "tem"
    atos_registrais ||--o{ averbacoes       : "recebe"
    pessoas       ||--o{ participantes_atos : "participa em"
```

---

## Imutabilidade

Todas as tabelas possuem triggers Postgres que bloqueiam `UPDATE` e `DELETE`:

```sql
-- dispara em qualquer tentativa de modificação
RAISE EXCEPTION 'Operação % não permitida: tabela % é imutável', TG_OP, TG_TABLE_NAME;
```

A imutabilidade é garantida no banco de dados, independentemente da camada de aplicação.

---

## Hash chain

Cada `INSERT` em `atos_registrais` dispara automaticamente um registro em `trilha_auditoria` com a fórmula:

```
hash_atual = SHA256(hash_anterior | operacao | operador_cpf | id_serventia | timestamp_utc)
```

- Separador: `|`
- Timestamp: sempre UTC com 3 dígitos de milissegundos — ex: `2024-01-15T18:30:00.123Z`
- UUID da serventia: minúsculas com hífens (formato canônico)
- Genesis hash: `"0" × 64`
- A cadeia é **independente por serventia**

O cálculo é replicado em Java (`HashChainIT`) e comparado com o valor produzido pelo trigger Postgres, garantindo equivalência entre as duas implementações.

---

## Migrations Flyway

| Versão | Descrição |
|--------|-----------|
| V001   | Tabelas `serventias` e `pessoas` |
| V002   | Tabelas `atos_registrais`, `participantes_atos` e `averbacoes` |
| V003   | Tabela `trilha_auditoria` + triggers de imutabilidade em todas as tabelas |
| V004   | Trigger de hash chain em `atos_registrais` (requer extensão `pgcrypto`) |
| V005   | Tabela `nin_blocos` + trigger de imutabilidade |

---

## Fora do escopo desta PoC

- API REST
- Integração com ac-otc e validação cripto de certificados OTC
- Lógica de alocação de blocos NIN
- TLS / autenticação
