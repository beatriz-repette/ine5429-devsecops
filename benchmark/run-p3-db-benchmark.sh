#!/usr/bin/env bash
#
# run-p3-db-benchmark.sh — sobe um Postgres efêmero via CLI do Docker,
# roda o P3DatabaseBenchmark (fluxo end-to-end com persistência) e derruba
# o container ao final.
#
# Por que CLI e não Testcontainers: neste ambiente o docker-java embarcado
# no Testcontainers negocia a API Docker 1.32, rejeitada pelo daemon
# (mín. 1.40). O CLI do Docker fala API atual e funciona sem ajustes.
#
set -euo pipefail

CONTAINER="ref-p3-bench-pg"
DB_NAME="ref_poc"
DB_USER="ref"
DB_PASS="ref"
# 5433 no host para não conflitar com um Postgres local já em 5432
DB_PORT="5433"
IMAGE="postgres:16-alpine"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

cleanup() {
    echo "[run] Removendo container $CONTAINER..."
    docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
}
trap cleanup EXIT

# Container anterior, se existir
docker rm -f "$CONTAINER" >/dev/null 2>&1 || true

echo "[run] Subindo Postgres ($IMAGE)..."
docker run -d --name "$CONTAINER" \
    -e POSTGRES_DB="$DB_NAME" \
    -e POSTGRES_USER="$DB_USER" \
    -e POSTGRES_PASSWORD="$DB_PASS" \
    -p "${DB_PORT}:5432" \
    "$IMAGE" >/dev/null

echo "[run] Aguardando Postgres autenticar via scram a partir do host..."
# IMPORTANTE: validar a auth pelo MESMO caminho do JDBC (host -> porta publicada),
# que chega pelo gateway do bridge e casa com a regra 'host all all all scram-sha-256'.
# Não usar 'docker exec ... -h 127.0.0.1': essa rota casa com a regra 'trust' do
# pg_hba e retorna sucesso ANTES da senha estar pronta, mascarando a corrida.
WAIT_CMD=()
if command -v psql >/dev/null 2>&1; then
    WAIT_CMD=(env PGPASSWORD="$DB_PASS" psql -h localhost -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -tAc 'SELECT 1')
else
    # Fallback: psql a partir de OUTRO container na rede do host (rota não-trust)
    WAIT_CMD=(docker run --rm --network host -e PGPASSWORD="$DB_PASS" "$IMAGE" \
              psql -h localhost -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -tAc 'SELECT 1')
fi

for i in $(seq 1 40); do
    if "${WAIT_CMD[@]}" >/dev/null 2>&1; then
        echo "[run] Postgres pronto e autenticando (scram via host)."
        break
    fi
    sleep 1
    if [[ "$i" == "40" ]]; then
        echo "[run] ERRO: Postgres não autenticou a tempo." >&2
        exit 1
    fi
done

echo "[run] Rodando P3DatabaseBenchmark..."
cd "$ROOT_DIR"
mvn -q -pl benchmark exec:java \
    -Dexec.mainClass=br.ufsc.ref.benchmark.P3DatabaseBenchmark \
    -Dp3.db.url="jdbc:postgresql://localhost:${DB_PORT}/${DB_NAME}" \
    -Dp3.db.user="$DB_USER" \
    -Dp3.db.pass="$DB_PASS"

echo "[run] Concluído."
