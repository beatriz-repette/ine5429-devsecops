#!/usr/bin/env bash
#
# Entrypoint da imagem 'app' (Java). Inicializa o SoftHSM2 (token do P2) e
# despacha para o comando pedido: 'benchmark', 'p3-db', 'demo' ou um comando
# arbitrário.
#
set -euo pipefail

# ── SoftHSM2: config + token (idempotente) ───────────────────────────────────
export SOFTHSM2_CONF="${SOFTHSM2_CONF:-$HOME/.config/softhsm2/softhsm2.conf}"
TOKENDIR="$(dirname "$SOFTHSM2_CONF")/tokens"

if [[ ! -f "$SOFTHSM2_CONF" ]]; then
    mkdir -p "$TOKENDIR"
    cat > "$SOFTHSM2_CONF" <<EOF
directories.tokendir = $TOKENDIR/
objectstore.backend = file
log.level = ERROR
slots.removable = false
slots.mechanisms = ALL
library.reset_on_fork = false
EOF
fi

# Inicializa o token só se ainda não existir um inicializado
if ! softhsm2-util --show-slots 2>/dev/null | grep -q "Label:.*poc-otc-benchmark"; then
    echo "[entrypoint] Inicializando token SoftHSM2..."
    softhsm2-util --init-token --slot 0 --label "poc-otc-benchmark" \
        --pin 1234 --so-pin 12345678 >/dev/null
fi
echo "[entrypoint] SoftHSM2 pronto (SOFTHSM2_CONF=$SOFTHSM2_CONF)."

# Conexão com o Postgres do compose (sobrescrevível por env)
P3_DB_URL="${P3_DB_URL:-jdbc:postgresql://postgres:5432/ref_poc}"
P3_DB_USER="${P3_DB_USER:-ref}"
P3_DB_PASS="${P3_DB_PASS:?defina P3_DB_PASS}"

run_benchmark() {
    echo "[entrypoint] === Benchmark P1/P2/P3 (memória + SoftHSM2 + cripto) ==="
    mvn -q -pl benchmark exec:java \
        -Dexec.mainClass=br.ufsc.ref.benchmark.BenchmarkRunner
}

run_p3db() {
    echo "[entrypoint] === Benchmark P3-DB (end-to-end com Postgres) ==="
    mvn -q -pl benchmark exec:java \
        -Dexec.mainClass=br.ufsc.ref.benchmark.P3DatabaseBenchmark \
        -Dp3.db.url="$P3_DB_URL" -Dp3.db.user="$P3_DB_USER" -Dp3.db.pass="$P3_DB_PASS"
}

run_demo() {
    echo "[entrypoint] === Demo integrada (IA → ato → OTC → trilha) ==="
    mvn -q -pl benchmark exec:java \
        -Dexec.mainClass=br.ufsc.ref.benchmark.DemoIntegrada \
        -Dp3.db.url="$P3_DB_URL" -Dp3.db.user="$P3_DB_USER" -Dp3.db.pass="$P3_DB_PASS" \
        -Dia.url="${IA_URL:-http://ia:8000}" \
        ${DEMO_TEXTO:+-Ddemo.texto="$DEMO_TEXTO"} \
        ${DEMO_TIPO:+-Ddemo.tipo="$DEMO_TIPO"} \
        ${DEMO_INTERATIVO:+-Ddemo.interativo="$DEMO_INTERATIVO"}
}

case "${1:-benchmark}" in
    benchmark) run_benchmark ;;
    p3-db)     run_p3db ;;
    demo)      run_demo ;;
    all)       run_benchmark; run_p3db ;;
    *)         exec "$@" ;;
esac
