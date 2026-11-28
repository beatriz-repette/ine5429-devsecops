#!/usr/bin/env python3
"""Acrescenta CISA KEV e EPSS (FIRST) às CVEs dos relatórios do Trivy."""
import datetime as dt
import json
import sys
import urllib.request
from pathlib import Path

KEV_URL = "https://www.cisa.gov/sites/default/files/feeds/known_exploited_vulnerabilities.json"
EPSS_URL = "https://api.first.org/data/v1/epss?cve="


def baixar(url):
    req = urllib.request.Request(url, headers={"User-Agent": "devsecops-pipeline"})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


def cves(diretorio: Path):
    ids = set()
    for arq in diretorio.glob("trivy-*.json"):
        for r in json.loads(arq.read_text()).get("Results") or []:
            for v in r.get("Vulnerabilities") or []:
                if v.get("VulnerabilityID", "").startswith("CVE-"):
                    ids.add(v["VulnerabilityID"])
    return sorted(ids)


def main(diretorio: str) -> int:
    d = Path(diretorio)
    ids = cves(d)
    saida = {"ok": False, "gerado_em": dt.datetime.now(dt.timezone.utc).isoformat(), "cves_consultadas": len(ids)}
    try:
        kev = baixar(KEV_URL)
        catalogo = {v["cveID"] for v in kev.get("vulnerabilities", [])}
        if not catalogo:
            raise ValueError("catálogo KEV vazio")
        epss = {}
        for i in range(0, len(ids), 100):
            for item in baixar(EPSS_URL + ",".join(ids[i:i + 100])).get("data", []):
                epss[item["cve"]] = float(item["epss"])
        saida.update(ok=True, kev_versao=kev.get("catalogVersion"), kev_total=len(catalogo),
                     kev=sorted(set(ids) & catalogo), epss=epss)
    except Exception as e:
        saida["erro"] = f"{type(e).__name__}: {e}"
    (d / "enriquecimento.json").write_text(json.dumps(saida, indent=2))
    print(json.dumps({k: v for k, v in saida.items() if k != "epss"}, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
