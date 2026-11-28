import glob
import json
import re
from collections import Counter
from urllib.parse import urlsplit

UUID = re.compile(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
SAIDA = "/zap/wrk/zap-alcance.json"


def _templates():
    padroes = []
    for arq in glob.glob("/zap/wrk/openapi-*.json"):
        with open(arq, encoding="utf-8") as f:
            for caminho in json.load(f).get("paths", {}):
                regex = "^" + re.sub(r"\\\{[^/]+?\\\}", "[^/]+", re.escape(caminho)) + "/?$"
                padroes.append((caminho.count("{"), re.compile(regex), caminho))
    return [(r, c) for _, r, c in sorted(padroes, key=lambda p: p[0])]


TEMPLATES = None


def _normalizar(url):
    global TEMPLATES
    if TEMPLATES is None:
        TEMPLATES = _templates()
    caminho = urlsplit(url).path or "/"
    for regex, template in TEMPLATES:
        if regex.match(caminho):
            return template
    return UUID.sub("{id}", caminho)


def zap_pre_shutdown(zap):
    contagem = Counter()
    amostras = {}
    urls = set()
    inicio, lote = 0, 500
    while True:
        mensagens = zap.core.messages(start=inicio, count=lote)
        if not mensagens:
            break
        for m in mensagens:
            linha = m.get("requestHeader", "").split("\r\n", 1)[0].split(" ")
            if len(linha) < 2:
                continue
            metodo, url = linha[0], linha[1]
            status = m.get("responseHeader", "").split("\r\n", 1)[0].split(" ")
            codigo = status[1] if len(status) > 1 and status[1] else "sem-resposta"
            urls.add(url)
            chave = (metodo, _normalizar(url), codigo)
            contagem[chave] += 1
            if chave not in amostras:
                amostras[chave] = m.get("requestBody", "")[:400]
        inicio += lote
    resultado = {
        "total_mensagens": sum(contagem.values()),
        "urls_distintas": len(urls),
        "endpoints": [
            {"metodo": m, "caminho": c, "status": s, "mensagens": n, "amostra_corpo": amostras[(m, c, s)]}
            for (m, c, s), n in sorted(contagem.items())
        ],
    }
    with open(SAIDA, "w", encoding="utf-8") as f:
        json.dump(resultado, f, ensure_ascii=False, indent=2)
