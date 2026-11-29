#!/usr/bin/env python3
"""Gate final do pipeline DevSecOps.

Lê os artefatos dos jobs de coleta (um diretório por categoria, cada um com
status.json e os relatórios brutos), aplica security-policy.yml e
security-exceptions.yml e decide se o pipeline é aprovado.

Saída: 0 = aprovado; 1 = reprovado (bloqueio ou falha de análise);
2 = erro de configuração da política/exceções (também reprova).
"""
from __future__ import annotations

import argparse
import datetime as dt
import fnmatch
import hashlib
import json
import re
import sys
from dataclasses import dataclass, field, asdict
from pathlib import Path

import yaml

BLOQUEAR, INVESTIGAR, LIBERAR = "BLOQUEAR", "INVESTIGAR", "LIBERAR"
APROVADO, BLOQUEADO, FALHA = "APROVADO", "BLOQUEADO", "FALHA_DE_ANALISE"
CAMPOS_EXCECAO = ("id", "tipo", "categoria", "regra", "alvo", "justificativa", "evidencia",
                  "risco_residual", "controles_compensatorios", "responsavel", "criada_em", "revisar_ate")
TIPOS_EXCECAO = ("falso_positivo", "nao_aplicavel", "risco_aceito", "fail_open")
CURINGA_PERMITIDO = re.compile(r"[0-9a-f]{40}:[^*]+:[a-z0-9-]+:\*")
UUID = re.compile(r"[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")


class FalhaDeAnalise(Exception):
    pass


class ErroDeConfiguracao(Exception):
    pass


@dataclass
class Achado:
    categoria: str
    ferramenta: str
    regra: str
    alvo: str
    severidade: str
    titulo: str
    decisao: str = LIBERAR
    motivo: str = ""
    excecao: str | None = None


@dataclass
class ResultadoCategoria:
    categoria: str
    estado: str = APROVADO
    ferramentas: list = field(default_factory=list)
    falhas: list = field(default_factory=list)
    cobertura: dict = field(default_factory=dict)
    achados: list = field(default_factory=list)


# ---------------------------------------------------------------- utilidades

def ler_json(caminho: Path):
    if not caminho.is_file():
        raise FalhaDeAnalise(f"relatório ausente: {caminho.name}")
    if caminho.stat().st_size == 0:
        raise FalhaDeAnalise(f"relatório vazio: {caminho.name}")
    try:
        return json.loads(caminho.read_text(encoding="utf-8"))
    except (json.JSONDecodeError, UnicodeDecodeError) as e:
        raise FalhaDeAnalise(f"relatório ilegível ({caminho.name}): {e}") from e


def ler_status(diretorio: Path, nome: str) -> dict:
    caminho = diretorio / nome
    if not caminho.is_file():
        raise FalhaDeAnalise(f"{nome} ausente: o job não executou ou não publicou o artefato")
    status = ler_json(caminho)
    if not status.get("concluido"):
        raise FalhaDeAnalise(f"{nome}: ferramenta não concluiu a execução")
    return status


def exigir_exit(status: dict, aceitos: set[int]):
    codigo = status.get("exit_code")
    if codigo not in aceitos:
        raise FalhaDeAnalise(
            f"{status.get('ferramenta')}: código de saída {codigo} indica erro de execução (aceitos: {sorted(aceitos)})")


def rel(caminho: str) -> str:
    c = caminho.replace("\\", "/")
    c = re.sub(r"^(\.\./)+", "/", c)
    for prefixo in ("/src/", "/repo/", "./"):
        if c.startswith(prefixo):
            c = c[len(prefixo):]
    return c.lstrip("/")


def casa(padroes, caminho: str) -> bool:
    return any(fnmatch.fnmatch(caminho, p) for p in padroes or [])


def sha256(caminho: Path) -> str:
    return hashlib.sha256(caminho.read_bytes()).hexdigest() if caminho.is_file() else "ausente"


# ---------------------------------------------------------------- categorias

def avaliar_secrets(d: Path, pol: dict, res: ResultadoCategoria):
    st = ler_status(d, "status.json")
    res.ferramentas.append(f"{st['ferramenta']} {st.get('versao', '?')}")
    exigir_exit(st, {0, 1})
    dados = ler_json(d / "gitleaks.json")
    if not isinstance(dados, list):
        raise FalhaDeAnalise("gitleaks.json não é uma lista de achados")
    varridos = int(st.get("commits_varridos") or 0)
    esperados = int(st.get("commits_sem_merge") or 0)
    res.cobertura = {"commits_varridos": varridos, "commits_sem_merge": esperados,
                     "commits_no_historico": st.get("commits_no_historico"), "checkout_raso": st.get("checkout_raso")}
    if pol.get("exigir_historico_completo", True) and str(st.get("checkout_raso")).lower() != "false":
        raise FalhaDeAnalise("checkout raso ou não informado: o histórico completo não estava disponível")
    if esperados < 1 or varridos < esperados:
        raise FalhaDeAnalise(f"Gitleaks varreu {varridos} de {esperados} commits: o histórico não foi analisado por inteiro")
    for a in dados:
        res.achados.append(Achado("secrets", "gitleaks", a.get("RuleID", "?"), a.get("Fingerprint", "?"),
                                  "ALTA", f"{a.get('File')}:{a.get('StartLine')} (commit {str(a.get('Commit'))[:8]})",
                                  BLOQUEAR, "todo segredo detectado bloqueia"))


def avaliar_sca(d: Path, pol: dict, res: ResultadoCategoria):
    st = ler_status(d, "status.json")
    res.ferramentas.append(f"{st['ferramenta']} {st.get('versao', '?')}")
    exigir_exit(st, {0})
    enr = ler_json(d / "enriquecimento.json")
    if not enr.get("ok"):
        raise FalhaDeAnalise(f"enriquecimento CISA KEV/EPSS indisponível ({enr.get('erro', 'sem detalhe')}): "
                             "sem ele não há como aplicar a política de SCA")
    kev, epss = set(enr.get("kev", [])), enr.get("epss", {})
    res.cobertura["enriquecimento_kev_epss"] = f"ok (KEV {enr.get('kev_versao', '?')})"
    for imagem, tipos in pol["alvos_obrigatorios"].items():
        dados = ler_json(d / f"trivy-{imagem}.json")
        resultados = dados.get("Results")
        if not isinstance(resultados, list):
            raise FalhaDeAnalise(f"trivy-{imagem}.json sem 'Results'")
        presentes = {r.get("Type") for r in resultados}
        faltando = [t for t in tipos if t not in presentes]
        if faltando:
            raise FalhaDeAnalise(f"Trivy não encontrou pacotes {faltando} na imagem {imagem}")
        res.cobertura[f"pacotes_{imagem}"] = sum(len(r.get("Packages") or []) for r in resultados)
        for r in resultados:
            classe = r.get("Class", "")
            for v in r.get("Vulnerabilities") or []:
                cve, sev = v.get("VulnerabilityID", "?"), v.get("Severity", "UNKNOWN")
                corrigida = bool(v.get("FixedVersion"))
                ach = Achado("sca", "trivy", cve, f"{imagem}:{v.get('PkgName')}@{v.get('InstalledVersion')}", sev,
                             f"{v.get('PkgName')} {v.get('InstalledVersion')} -> {v.get('FixedVersion') or 'sem correção'}"
                             f" [{classe}] EPSS={epss.get(cve, 'n/d')}")
                ach.decisao, ach.motivo = decidir_cve(pol, classe, sev, corrigida, cve in kev, epss.get(cve))
                res.achados.append(ach)


def decidir_cve(pol, classe, sev, corrigida, em_kev, epss):
    if em_kev and pol.get("bloquear_kev", True):
        return BLOQUEAR, "CVE no catálogo CISA KEV (exploração conhecida)"
    if sev not in ("CRITICAL", "HIGH", "MEDIUM", "LOW"):
        return INVESTIGAR, f"severidade {sev}: sem classificação, exige triagem manual"
    if classe == "os-pkgs":
        if sev in pol["so"]["bloquear_com_correcao"] and corrigida:
            return BLOQUEAR, f"pacote do SO {sev} com correção disponível"
        if sev in pol["so"]["investigar"]:
            return INVESTIGAR, f"pacote do SO {sev}: depende da imagem base"
        return LIBERAR, f"pacote do SO {sev}, fora das severidades que exigem ação"
    if sev in pol["bloquear_com_correcao"] and corrigida:
        return BLOQUEAR, f"biblioteca de runtime {sev} com correção disponível"
    if sev in pol["bloquear_com_correcao"]:
        return INVESTIGAR, f"biblioteca de runtime {sev} sem correção disponível"
    if sev == "MEDIUM" and corrigida and epss is None:
        return INVESTIGAR, "MEDIUM com correção sem EPSS publicado: triagem manual"
    if sev == "MEDIUM" and corrigida and float(epss) >= pol["epss_limite_media"]:
        return BLOQUEAR, f"MEDIUM com correção e EPSS {epss} >= {pol['epss_limite_media']}"
    return LIBERAR, "severidade e probabilidade de exploração baixas"


def avaliar_sast(d: Path, pol: dict, res: ResultadoCategoria):
    st = ler_status(d, "status.json")
    res.ferramentas.append(f"{st['ferramenta']} {st.get('versao', '?')} ({', '.join(st.get('rulesets', []))})")
    exigir_exit(st, {0, 1})
    dados = ler_json(d / "semgrep.json")
    if not isinstance(dados.get("results"), list):
        raise FalhaDeAnalise("semgrep.json sem 'results'")
    fatais = [e for e in dados.get("errors", []) if e.get("level") == "error"]
    if fatais:
        raise FalhaDeAnalise(f"Semgrep registrou {len(fatais)} erro(s) fatal(is): {fatais[0].get('message', '')[:120]}")
    escaneados = {rel(p) for p in (dados.get("paths") or {}).get("scanned", [])}
    regras = int(st.get("regras_executadas") or 0)
    res.cobertura = {"arquivos_escaneados": len(escaneados), "regras_executadas": regras}
    faltando = [a for a in pol["cobertura_minima"]["arquivos_obrigatorios"] if a not in escaneados]
    if faltando:
        raise FalhaDeAnalise(f"arquivos obrigatórios fora da análise SAST: {faltando}")
    if regras < pol["cobertura_minima"].get("regras_minimas", 1):
        raise FalhaDeAnalise(f"Semgrep executou só {regras} regras")
    for r in dados["results"]:
        caminho = rel(r.get("path", "?"))
        sev = r.get("extra", {}).get("severity", "INFO")
        ach = Achado("sast", "semgrep", r.get("check_id", "?"), caminho, sev,
                     f"linha {r.get('start', {}).get('line')}: {r.get('extra', {}).get('message', '')[:140]}")
        if casa(pol.get("caminhos_de_teste"), caminho):
            ach.decisao, ach.motivo = INVESTIGAR, "código de teste, fora da superfície em produção"
        elif sev in pol["bloquear_severidades"]:
            ach.decisao, ach.motivo = BLOQUEAR, f"severidade {sev}"
        elif sev in pol["bloquear_na_superficie_exposta"] and casa(pol["superficie_exposta"], caminho):
            ach.decisao, ach.motivo = BLOQUEAR, f"{sev} em código exposto por HTTP"
        elif sev == "INFO":
            ach.decisao, ach.motivo = LIBERAR, "informativo"
        elif sev == "WARNING":
            ach.decisao, ach.motivo = INVESTIGAR, f"{sev} fora da superfície exposta"
        else:
            ach.decisao, ach.motivo = INVESTIGAR, f"severidade {sev} desconhecida pela política: triagem manual"
        res.achados.append(ach)


def avaliar_iac(d: Path, pol: dict, res: ResultadoCategoria):
    st_c = ler_status(d, "status-checkov.json")
    st_k = ler_status(d, "status-kics.json")
    res.ferramentas += [f"{st_c['ferramenta']} {st_c.get('versao', '?')}", f"{st_k['ferramenta']} {st_k.get('versao', '?')}"]
    exigir_exit(st_c, {0, 1})
    exigir_exit(st_k, {0, 20, 30, 40, 50, 60})

    dados = ler_json(d / "checkov.json")
    blocos = dados if isinstance(dados, list) else [dados]
    vistos = {}
    for b in blocos:
        if "check_type" not in b:
            continue
        s = b.get("summary", {})
        vistos[b["check_type"]] = s.get("passed", 0) + s.get("failed", 0)
        for c in b.get("results", {}).get("failed_checks", []):
            cid, arq = c.get("check_id", "?"), rel(c.get("file_path", "?"))
            ach = Achado("iac", "checkov", cid, arq, "n/d (Checkov OSS)", c.get("check_name", "")[:120])
            if cid in pol["checkov_bloquear"]:
                ach.decisao, ach.motivo = BLOQUEAR, pol["checkov_bloquear"][cid]
            else:
                ach.decisao, ach.motivo = INVESTIGAR, pol["checkov_investigar"].get(cid, "check fora da lista de bloqueio")
            res.achados.append(ach)
    for fw in pol["checkov_frameworks_obrigatorios"]:
        if not vistos.get(fw):
            raise FalhaDeAnalise(f"Checkov não avaliou nenhum recurso do framework '{fw}'")

    kics = ler_json(d / "kics.json")
    if not isinstance(kics.get("queries"), list) or int(kics.get("files_scanned", 0)) < 1:
        raise FalhaDeAnalise("KICS não analisou nenhum arquivo")
    res.cobertura = {"checkov_checks_por_framework": vistos, "kics_arquivos": kics.get("files_scanned")}
    for q in kics["queries"]:
        for f in q.get("files", []):
            alvo = f"{rel(f.get('file_name', '?'))}#{f.get('search_key') or 'L' + str(f.get('line'))}"
            ach = Achado("iac", "kics", q.get("query_id", "?"), alvo, q.get("severity", "?"),
                         f"{q.get('query_name')} (linha {f.get('line')})")
            if q.get("query_id") in pol["kics_bloquear_queries"]:
                ach.decisao, ach.motivo = BLOQUEAR, pol["kics_bloquear_queries"][q["query_id"]]
            elif q.get("severity") in pol["kics_bloquear_severidades"]:
                ach.decisao, ach.motivo = BLOQUEAR, f"severidade {q.get('severity')} no KICS"
            elif q.get("severity") in ("INFO", "TRACE"):
                ach.decisao, ach.motivo = LIBERAR, "informativo"
            else:
                ach.decisao, ach.motivo = INVESTIGAR, "query fora da lista de bloqueio"
            res.achados.append(ach)


def avaliar_dast(d: Path, pol: dict, res: ResultadoCategoria):
    st = ler_status(d, "status.json")
    res.ferramentas.append(f"{st['ferramenta']} {st.get('versao', '?')}")
    seed = ler_json(d / "seed.json")
    if not seed.get("seed_ok"):
        raise FalhaDeAnalise("seed da API falhou: a aplicação não respondeu ao fluxo funcional antes do scan")
    usuarios = ler_json(d / "usuarios.json")
    for svc in pol.get("containers_nao_root", []):
        uid = str(usuarios.get(svc, "")).strip()
        if not uid.isdigit():
            raise FalhaDeAnalise(f"não foi possível verificar o usuário do container {svc} em execução")
        res.cobertura[f"uid_{svc}"] = uid
        if uid == "0":
            res.achados.append(Achado("dast", "docker", "container-root-em-execucao", svc, "ALTA",
                                      f"processo principal do container {svc} roda com uid 0",
                                      BLOQUEAR, "regressão do ciclo CKV_DOCKER_3: container exposto rodando como root"))
    for alvo, exigidos in pol["alcance_obrigatorio"].items():
        codigo = (d / f"zap-{alvo}.exit")
        rc = int(codigo.read_text().strip()) if codigo.is_file() else None
        if rc not in (0, 1, 2):
            raise FalhaDeAnalise(f"ZAP ({alvo}) terminou com código {rc}: scan não concluído")
        alcance = ler_json(d / f"zap-{alvo}-alcance.json")
        endpoints = alcance.get("endpoints", [])
        res.cobertura[f"{alvo}_mensagens"] = alcance.get("total_mensagens", 0)
        res.cobertura[f"{alvo}_urls"] = alcance.get("urls_distintas", 0)
        for e in exigidos:
            vistos = [x for x in endpoints if x["metodo"] == e["metodo"] and x["caminho"] == e["caminho"]]
            ok2xx = [x for x in vistos if str(x.get("status", "")).startswith("2")]
            res.cobertura[f"{alvo} {e['metodo']} {e['caminho']}"] = (
                f"{sum(x['mensagens'] for x in vistos)} req, {sum(x['mensagens'] for x in ok2xx)} com 2xx")
            if not vistos or (e.get("exige_2xx") and not ok2xx):
                raise FalhaDeAnalise(
                    f"ZAP ({alvo}) não alcançou {e['metodo']} {e['caminho']}" + (" com resposta 2xx" if vistos else ""))
            total = sum(x["mensagens"] for x in vistos)
            if total < e.get("min_requisicoes", 1):
                raise FalhaDeAnalise(f"ZAP ({alvo}) enviou só {total} requisições a {e['metodo']} {e['caminho']} "
                                     f"(mínimo {e['min_requisicoes']}): o endpoint não foi efetivamente testado")
        templates = templates_openapi(d / f"openapi-{alvo}.json")
        relatorio = ler_json(d / f"zap-{alvo}.json")
        if not isinstance(relatorio.get("site"), list) or not relatorio["site"]:
            raise FalhaDeAnalise(f"zap-{alvo}.json sem sites analisados")
        for site in relatorio["site"]:
            for a in site.get("alerts", []):
                risco, conf = int(a.get("riskcode", 0)), int(a.get("confidence", 0))
                locais = sorted({f"{i.get('method')} {normalizar_caminho(i.get('uri', ''), templates)}"
                                 for i in a.get("instances", [])}) or ["?"]
                for local in locais:
                    ach = Achado("dast", "zap", str(a.get("pluginid")), f"{alvo}:{local}", a.get("riskdesc", "?"),
                                 a.get("alert", "")[:100])
                    if conf == 0:
                        ach.decisao, ach.motivo = LIBERAR, "o próprio ZAP marcou como falso positivo"
                    elif risco >= pol["bloquear_risco_minimo"] and conf >= pol["confianca_minima"]:
                        ach.decisao, ach.motivo = BLOQUEAR, "risco alto com confiança suficiente"
                    elif risco == 2 and str(a.get("pluginid")) in pol["bloquear_medio_plugins"]:
                        ach.decisao, ach.motivo = BLOQUEAR, pol["bloquear_medio_plugins"][str(a.get("pluginid"))]
                    elif risco == 0:
                        ach.decisao, ach.motivo = LIBERAR, "informativo"
                    else:
                        ach.decisao, ach.motivo = INVESTIGAR, "risco baixo/médio fora da lista de bloqueio"
                    res.achados.append(ach)


def templates_openapi(caminho: Path) -> list:
    if not caminho.is_file():
        return []
    try:
        paths = json.loads(caminho.read_text(encoding="utf-8")).get("paths", {})
    except (json.JSONDecodeError, UnicodeDecodeError):
        return []
    padroes = [(p.count("{"), re.compile("^" + re.sub(r"\\\{[^/]+?\\\}", "[^/]+", re.escape(p)) + "/?$"), p) for p in paths]
    return [(r, p) for _, r, p in sorted(padroes, key=lambda x: x[0])]


def normalizar_caminho(uri: str, templates: list) -> str:
    caminho = re.sub(r"^[a-z]+://[^/]+", "", uri.split("?")[0]) or "/"
    for regex, template in templates:
        if regex.match(caminho):
            return template
    caminho = UUID.sub("{id}", caminho)
    return caminho if not templates else "(caminho fora da especificação)"


AVALIADORES = {"secrets": avaliar_secrets, "sca": avaliar_sca, "sast": avaliar_sast,
               "iac": avaliar_iac, "dast": avaliar_dast}


# ---------------------------------------------------------------- exceções

def carregar_excecoes(caminho: Path, max_dias: int) -> list[dict]:
    if not caminho.is_file():
        raise ErroDeConfiguracao(f"arquivo de exceções ausente: {caminho}")
    dados = yaml.safe_load(caminho.read_text(encoding="utf-8")) or {}
    excecoes = dados.get("excecoes") or []
    ids = set()
    for e in excecoes:
        faltando = [c for c in CAMPOS_EXCECAO if not str(e.get(c, "")).strip()]
        if faltando:
            raise ErroDeConfiguracao(f"exceção {e.get('id', '?')} sem os campos {faltando}")
        if e["tipo"] not in TIPOS_EXCECAO:
            raise ErroDeConfiguracao(f"exceção {e['id']}: tipo inválido {e['tipo']}")
        if e["id"] in ids:
            raise ErroDeConfiguracao(f"exceção duplicada: {e['id']}")
        ids.add(e["id"])
        criada, revisar = dt.date.fromisoformat(str(e["criada_em"])), dt.date.fromisoformat(str(e["revisar_ate"]))
        if (revisar - criada).days > max_dias:
            raise ErroDeConfiguracao(f"exceção {e['id']}: prazo de revisão maior que {max_dias} dias")
        tem_curinga = any(c in e["alvo"] for c in "*?[]")
        if e["tipo"] != "fail_open" and tem_curinga and not (e["categoria"] == "secrets" and CURINGA_PERMITIDO.fullmatch(e["alvo"])):
            raise ErroDeConfiguracao(f"exceção {e['id']}: curinga só é aceito no fim de um alvo de secrets "
                                     "preso a um commit e um arquivo (commit:arquivo:regra:*)")
    return excecoes


def aplicar_excecoes(resultados: dict, excecoes: list[dict], hoje: dt.date) -> tuple[list, list]:
    vencidas, orfas = [], []
    for e in excecoes:
        vencida = dt.date.fromisoformat(str(e["revisar_ate"])) < hoje
        usada = False
        if e["categoria"] == "manual":
            if vencida:
                vencidas.append(e["id"])
            continue
        res = resultados.get(e["categoria"])
        if res is None:
            orfas.append(e["id"])
            continue
        if e["tipo"] == "fail_open":
            if res.estado == FALHA and e["regra"] == FALHA and any(e["alvo"] in f for f in res.falhas):
                usada = True
                if not vencida:
                    res.estado = APROVADO
                    res.falhas = [f"[fail-open {e['id']}] {f}" for f in res.falhas]
        else:
            for a in res.achados:
                if a.regra == e["regra"] and fnmatch.fnmatch(a.alvo, e["alvo"]) and a.decisao != LIBERAR:
                    usada = True
                    if not vencida:
                        a.excecao, a.decisao = e["id"], LIBERAR
                        a.motivo = f"exceção {e['tipo']} {e['id']} (revisar até {e['revisar_ate']})"
        if vencida:
            vencidas.append(e["id"])
        elif not usada:
            orfas.append(e["id"])
    return vencidas, orfas


# ---------------------------------------------------------------- execução

def executar(artefatos: Path, politica_path: Path, excecoes_path: Path, hoje: dt.date, simulacao: str = "") -> dict:
    politica = yaml.safe_load(politica_path.read_text(encoding="utf-8"))
    excecoes = carregar_excecoes(excecoes_path, int(politica.get("max_dias_excecao", 30)))
    resultados = {}
    for cat in politica["categorias_obrigatorias"]:
        res = ResultadoCategoria(cat)
        try:
            AVALIADORES[cat](artefatos / cat, politica[cat], res)
        except FalhaDeAnalise as e:
            res.estado, res.falhas = FALHA, [str(e)]
            res.achados = []
        resultados[cat] = res
    vencidas, orfas = aplicar_excecoes(resultados, excecoes, hoje)
    for res in resultados.values():
        if res.estado != FALHA:
            res.estado = BLOQUEADO if any(a.decisao == BLOQUEAR for a in res.achados) else APROVADO
    aprovado = all(r.estado == APROVADO for r in resultados.values()) and not vencidas
    return {
        "decisao": "APROVADO" if aprovado else "REPROVADO",
        "data_referencia": hoje.isoformat(),
        "simulacao": simulacao or None,
        "integridade": {
            "security-policy.yml": sha256(politica_path),
            "security-exceptions.yml": sha256(excecoes_path),
            "security_gate.py": sha256(Path(__file__)),
        },
        "excecoes_vencidas": vencidas,
        "excecoes_orfas": orfas,
        "categorias": {k: {**asdict(v), "achados": [asdict(a) for a in v.achados]} for k, v in resultados.items()},
    }


def resumo_markdown(r: dict) -> str:
    linhas = [f"## Security gate: **{r['decisao']}**", ""]
    if r.get("simulacao"):
        linhas += [f"> Execução com simulação controlada de falha operacional: `{r['simulacao']}`", ""]
    linhas += ["| Categoria | Ferramenta | Estado | Bloquear | Investigar | Liberado | Exceções |",
               "| --- | --- | --- | --- | --- | --- | --- |"]
    for c in r["categorias"].values():
        ach = c["achados"]
        n = lambda d: sum(1 for a in ach if a["decisao"] == d)
        linhas.append(f"| {c['categoria']} | {'; '.join(c['ferramentas']) or '-'} | **{c['estado']}** | {n(BLOQUEAR)} | "
                      f"{n(INVESTIGAR)} | {n(LIBERAR)} | {sum(1 for a in ach if a['excecao'])} |")
    for c in r["categorias"].values():
        if c["falhas"]:
            linhas += ["", f"### {c['categoria']}: falha de análise", *[f"- {f}" for f in c["falhas"]]]
        bloq = [a for a in c["achados"] if a["decisao"] == BLOQUEAR]
        if bloq:
            linhas += ["", f"### {c['categoria']}: achados bloqueantes", "| Regra | Alvo | Severidade | Motivo |", "| --- | --- | --- | --- |"]
            linhas += [f"| {a['regra']} | `{a['alvo']}` | {a['severidade']} | {a['motivo']} |" for a in bloq[:40]]
        inv = [a for a in c["achados"] if a["decisao"] == INVESTIGAR]
        if inv:
            linhas += ["", f"<details><summary>{c['categoria']}: {len(inv)} a investigar</summary>", "",
                       "| Regra | Alvo | Severidade | Motivo |", "| --- | --- | --- | --- |"]
            linhas += [f"| {a['regra']} | `{a['alvo']}` | {a['severidade']} | {a['motivo']} |" for a in inv[:60]]
            linhas += ["", "</details>"]
        if c["cobertura"]:
            linhas += ["", f"<details><summary>{c['categoria']}: cobertura</summary>", "",
                       *[f"- {k}: {v}" for k, v in c["cobertura"].items()], "", "</details>"]
    if r["excecoes_vencidas"]:
        linhas += ["", f"**Exceções vencidas (bloqueiam):** {', '.join(r['excecoes_vencidas'])}"]
    if r["excecoes_orfas"]:
        linhas += ["", f"Exceções órfãs (não casaram com nenhum achado; revisar/remover): {', '.join(r['excecoes_orfas'])}"]
    linhas += ["", "Integridade dos controles (SHA-256):", *[f"- `{k}`: `{v}`" for k, v in r["integridade"].items()]]
    return "\n".join(linhas) + "\n"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--artefatos", type=Path, required=True)
    ap.add_argument("--politica", type=Path, default=Path("security-policy.yml"))
    ap.add_argument("--excecoes", type=Path, default=Path("security-exceptions.yml"))
    ap.add_argument("--hoje", type=dt.date.fromisoformat, default=dt.date.today())
    ap.add_argument("--saida", type=Path, default=Path("gate-resultado.json"))
    ap.add_argument("--resumo", type=Path)
    ap.add_argument("--simulacao", default="")
    args = ap.parse_args(argv)
    try:
        r = executar(args.artefatos, args.politica, args.excecoes, args.hoje, args.simulacao)
    except (ErroDeConfiguracao, KeyError, ValueError, yaml.YAMLError) as e:
        print(f"ERRO DE CONFIGURAÇÃO DO GATE: {e}", file=sys.stderr)
        return 2
    args.saida.write_text(json.dumps(r, ensure_ascii=False, indent=2), encoding="utf-8")
    md = resumo_markdown(r)
    print(md)
    if args.resumo:
        with args.resumo.open("a", encoding="utf-8") as f:
            f.write(md)
    return 0 if r["decisao"] == "APROVADO" else 1


if __name__ == "__main__":
    sys.exit(main())
