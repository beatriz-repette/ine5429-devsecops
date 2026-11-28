#!/usr/bin/env python3
"""Uso: escrever_status.py <arquivo> chave=valor ... (listas com vírgula em chaves terminadas em 's')."""
import datetime as dt
import json
import os
import sys


def valor(chave, v):
    if v.lstrip("-").isdigit():
        return int(v)
    if chave in ("rulesets", "relatorios", "alvos"):
        return [x for x in v.split(",") if x]
    return v


status = {"concluido": True, "commit": os.environ.get("GITHUB_SHA", ""),
          "execucao": os.environ.get("GITHUB_RUN_ID", ""),
          "gerado_em": dt.datetime.now(dt.timezone.utc).isoformat()}
for par in sys.argv[2:]:
    k, _, v = par.partition("=")
    status[k] = valor(k, v)
with open(sys.argv[1], "w", encoding="utf-8") as f:
    json.dump(status, f, ensure_ascii=False, indent=2)
print(json.dumps(status, ensure_ascii=False))
