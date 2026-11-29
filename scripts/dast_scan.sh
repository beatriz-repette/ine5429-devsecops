#!/usr/bin/env bash
# Uso: dast_scan.sh <rede-docker> <dir-saida> <imagem-zap> [url-api] [url-ia]
# Faz o seed da API (serventia + ato válidos), roda o ZAP API scan contra as
# duas APIs e grava relatórios e alcance em <dir-saida>. Não decide nada: o
# security-gate interpreta os arquivos.
set -uo pipefail

REDE="$1"; SAIDA="$2"; ZAP_IMG="$3"
API="${4:-http://api:8080}"; IA="${5:-http://ia:8000}"
PH_SERVENTIA="0193a0c0-0000-7000-8000-00000000a001"
PH_ATO="0193a0c0-0000-7000-8000-00000000b001"

mkdir -p "$SAIDA"; chmod 777 "$SAIDA"
cp "$(dirname "$0")/zap_hooks.py" "$SAIDA/"

curl_rede() { docker run --rm --network "$REDE" curlimages/curl:8.11.1@sha256:c1fe1679c34d9784c1b0d1e5f62ac0a79fca01fb6377cdd33e90473c6f9f9a69 -s "$@"; }

SV=$(curl_rede -X POST "$API/serventias" -H 'Content-Type: application/json' \
  -d '{"cns":"777001","nome":"Serventia Seed DAST","municipio":"Florianópolis","uf":"SC"}')
SID=$(echo "$SV" | jq -r '.id // empty')
AT=$(curl_rede -X POST "$API/atos" -H 'Content-Type: application/json' \
  -d "{\"serventiaId\":\"$SID\",\"tipoAto\":\"OBITO\",\"livro\":\"C\",\"folha\":\"01\",\"termo\":\"001\",\"dataAto\":\"2026-11-28\",\"operadorCpf\":\"12345678901\",\"participantes\":[{\"papel\":\"FALECIDO\",\"nome\":\"Pessoa Fictícia\",\"cpf\":\"33333333333\",\"dataNascimento\":\"1950-01-01\"}]}")
AID=$(echo "$AT" | jq -r '.id // empty')
curl_rede "$API/v3/api-docs" > "$SAIDA/openapi-api.json" || true
curl_rede "$IA/openapi.json" > "$SAIDA/openapi-ia.json" || true
jq -n --arg sid "$SID" --arg aid "$AID" '{serventia_id:$sid, ato_id:$aid, seed_ok:(($sid|length)>0 and ($aid|length)>0)}' > "$SAIDA/seed.json"
cat "$SAIDA/seed.json"

regra() {
  local i="$1" tipo="$2" de="$3" para="$4"
  echo "-config replacer.full_list($i).description=seed$i -config replacer.full_list($i).enabled=true -config replacer.full_list($i).matchtype=$tipo -config replacer.full_list($i).matchstr=$de -config replacer.full_list($i).regex=false -config replacer.full_list($i).replacement=$para"
}
VETORES="-config scanner.injectable=19"
REPLACER="$VETORES $(regra 0 REQ_HEADER_STR "$PH_SERVENTIA" "${SID:-$PH_SERVENTIA}") $(regra 1 REQ_BODY_STR "$PH_SERVENTIA" "${SID:-$PH_SERVENTIA}") $(regra 2 REQ_HEADER_STR "$PH_ATO" "${AID:-$PH_ATO}")"

zap() {
  local nome="$1" alvo="$2" extra="$3"
  docker run --rm --network "$REDE" -v "$SAIDA":/zap/wrk:rw "$ZAP_IMG" \
    zap-api-scan.py -t "$alvo" -f openapi -I \
      -J "zap-$nome.json" -r "zap-$nome.html" \
      --hook=/zap/wrk/zap_hooks.py -z "$extra" > "$SAIDA/zap-$nome.log" 2>&1
  local rc=$?
  [ -f "$SAIDA/zap-alcance.json" ] && mv "$SAIDA/zap-alcance.json" "$SAIDA/zap-$nome-alcance.json"
  echo "$rc" > "$SAIDA/zap-$nome.exit"
}

zap api "$API/v3/api-docs" "$REPLACER"
zap ia "$IA/openapi.json" "$VETORES"
