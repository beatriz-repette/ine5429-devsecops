#!/usr/bin/env bash
# Monta entrega/ine5429-devsecops-pipeline.zip com tudo que o workflow invoca
# e os diffs da correção do ciclo. Uso: entrega/montar_zip.sh <sha-vermelho> <sha-verde>
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
VERMELHO="$1"; VERDE="$2"
TMP=$(mktemp -d); DEST="$TMP/ine5429-devsecops-pipeline"
mkdir -p "$DEST/diffs"
git ls-files .github/workflows scripts tests .semgrep security-policy.yml security-exceptions.yml \
  docker-compose.yml docker/Dockerfile docker/api.Dockerfile demo-ia/Dockerfile .env.example .dockerignore \
  docs/triagem.md docs/uso-de-ia.md docs/ciclo.md docs/plano.md docs/evidencias \
  | while read -r f; do mkdir -p "$DEST/$(dirname "$f")"; cp "$f" "$DEST/$f"; done
git diff "$VERMELHO" "$VERDE" > "$DEST/diffs/ciclo-correcao-${VERMELHO:0:7}-${VERDE:0:7}.diff"
{ echo "# git diff $VERMELHO $VERDE -- security-policy.yml security-exceptions.yml scripts/security_gate.py"
  echo "# Saída vazia abaixo desta linha = política, exceções e gate idênticos nas execuções vermelha e verde."
  git diff "$VERMELHO" "$VERDE" -- security-policy.yml security-exceptions.yml scripts/security_gate.py; } \
  > "$DEST/diffs/politica-entre-vermelho-e-verde.diff"
git diff 271008e "$VERDE" -- pom.xml ref-core/pom.xml demo-ia docker-compose.yml > "$DEST/diffs/correcoes-da-triagem.diff"
git diff 5fe7119^1 5fe7119 -- ref-core docker docker-compose.yml > "$DEST/diffs/adaptacao-http-pr1.diff"
cp entrega/LEIAME-zip.md "$DEST/LEIAME.md"
rm -f entrega/ine5429-devsecops-pipeline.zip
(cd "$TMP" && zip -qr - ine5429-devsecops-pipeline) > entrega/ine5429-devsecops-pipeline.zip
rm -rf "$TMP"
unzip -l entrega/ine5429-devsecops-pipeline.zip
