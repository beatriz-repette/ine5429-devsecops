# PoC OTC-REF — execução via Docker

Tudo (banco, benchmarks, IA e a demo integrada) roda em containers — não é
preciso instalar Java, Maven, SoftHSM2 ou Python na máquina, só Docker.

## Serviços (`docker-compose.yml`)

| Serviço     | Imagem                  | Papel                                                        |
|-------------|-------------------------|--------------------------------------------------------------|
| `postgres`  | postgres:16-alpine      | Banco do ref-core (schema via Flyway).                       |
| `ia`        | poc-otc-ia (Python)     | Classificador de risco de averbações — `POST /classificar`. |
| `app`       | poc-otc-app (Java)      | Compila o projeto; roda benchmarks e a demo. SoftHSM2 embutido. |
| `graficos`  | poc-otc-ia (one-shot)   | Gera os PNGs a partir do `benchmark_results.json`.          |

## Senha do Postgres

O compose lê `POSTGRES_PASSWORD` do ambiente ou de um `.env` (fora do git). Antes do primeiro uso: `cp .env.example .env` e troque o valor.

## Rodar o benchmark completo (one-shot)

```bash
docker compose up --build
```

Sobe o Postgres e a IA, roda P1/P2/P3 + P3-DB no `app` e, ao terminar, o
serviço `graficos` gera os PNGs. Resultados aparecem no host em
`benchmark/resultados/` (JSON + 4 gráficos). A IA continua de pé para a demo;
encerre com `Ctrl+C` ou `docker compose down`.

## Rodar a demo integrada (para a apresentação)

Com a stack de pé (`docker compose up -d postgres ia`):

```bash
docker compose run --rm app demo
```

Mostra a história completa: **averbação → aval da IA → submissão do ato →
OTC emitido → trilha de auditoria**. Para usar um texto próprio:

```bash
docker compose run --rm -e DEMO_TEXTO="Altera de Carlos para Beatriz." app demo
```

(uma averbação "suspeita" faz a IA sinalizar revisão humana antes do registro)

## Comandos avulsos

```bash
docker compose run --rm app benchmark            # só P1/P2/P3 (memória + SoftHSM2 + cripto)
docker compose run --rm app p3-db                # só P3 end-to-end com Postgres
docker compose run --rm --no-deps graficos       # regenerar gráficos do JSON existente
```

A API da IA também fica acessível no host em <http://localhost:8000/docs>.

## Notas

- O modelo de IA em `demo-ia/modelos/` é um **snapshot congelado** do
  classificador v3 treinado em `ia/`. Para atualizá-lo, recopie o `.joblib`
  e o `feature_engineering.py` e reconstrua a imagem `ia`.
- Dentro do Compose o P3-DB conversa com o Postgres pela rede interna do
  Docker — sem Testcontainers e sem conflito de porta no host.
