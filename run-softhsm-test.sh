#!/usr/bin/env bash
#
# run-softhsm-test.sh — compila e executa o TestSoftHSM contra o SoftHSM2.
#
# Encapsula a configuração necessária para acessar o HSM simulado:
#   - aponta SOFTHSM2_CONF para a config do usuário (tokens em ~/.config)
#   - localiza a biblioteca PKCS#11 do SoftHSM2 automaticamente
#   - compila e roda o teste, gerando uma chave EC no token
#
# Uso:
#   ./run-softhsm-test.sh [PIN]
#
# PIN é opcional (default: 1234).
#
set -euo pipefail

# Diretório onde este script (e o TestSoftHSM.java) vivem.
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# Config do SoftHSM2 no espaço do usuário (não exige root).
export SOFTHSM2_CONF="${SOFTHSM2_CONF:-$HOME/.config/softhsm2/softhsm2.conf}"

PIN="${1:-1234}"

# ── Localiza a biblioteca PKCS#11 ────────────────────────────────────────────
LIB_PATH="$(find /usr/lib /lib -name 'libsofthsm2.so' 2>/dev/null | head -n 1)"
if [[ -z "$LIB_PATH" ]]; then
    echo "ERRO: libsofthsm2.so não encontrada. Instale com: sudo apt-get install -y softhsm2" >&2
    exit 1
fi

if [[ ! -f "$SOFTHSM2_CONF" ]]; then
    echo "ERRO: config não encontrada em $SOFTHSM2_CONF" >&2
    echo "Crie o token primeiro (veja o README) ou ajuste SOFTHSM2_CONF." >&2
    exit 1
fi

echo "SOFTHSM2_CONF = $SOFTHSM2_CONF"
echo "Lib PKCS#11   = $LIB_PATH"
echo

# ── Compila e executa ────────────────────────────────────────────────────────
cd "$SCRIPT_DIR"
echo "Compilando TestSoftHSM.java..."
javac TestSoftHSM.java

echo "Executando teste..."
java TestSoftHSM "$LIB_PATH" "$PIN"
