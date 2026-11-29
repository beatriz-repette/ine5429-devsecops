import datetime as dt
import json
import shutil
import sys
from pathlib import Path

import pytest
import yaml

RAIZ = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(RAIZ / "scripts"))
import security_gate as gate  # noqa: E402

HOJE = dt.date(2026, 11, 28)


def escrever(caminho: Path, dados):
    caminho.parent.mkdir(parents=True, exist_ok=True)
    caminho.write_text(dados if isinstance(dados, str) else json.dumps(dados), encoding="utf-8")


def status(ferramenta, exit_code=0, **extra):
    return {"concluido": True, "ferramenta": ferramenta, "versao": "x", "exit_code": exit_code, **extra}


@pytest.fixture
def art(tmp_path):
    a = tmp_path / "artefatos"
    escrever(a / "secrets/status.json", status("gitleaks", commits_varridos=40, commits_no_historico=43,
                                                commits_sem_merge=40, checkout_raso="false"))
    escrever(a / "secrets/gitleaks.json", [])
    escrever(a / "sca/status.json", status("trivy"))
    escrever(a / "sca/enriquecimento.json", {"ok": True, "kev": [], "epss": {}})
    escrever(a / "sca/trivy-api.json", {"Results": [{"Type": "jar", "Class": "lang-pkgs", "Packages": [{}]}]})
    escrever(a / "sca/trivy-ia.json", {"Results": [{"Type": "python-pkg", "Class": "lang-pkgs", "Packages": [{}]}]})
    escrever(a / "sast/status.json", status("semgrep", regras_executadas=200, rulesets=["p/java"]))
    obrig = yaml.safe_load((RAIZ / "security-policy.yml").read_text())["sast"]["cobertura_minima"]["arquivos_obrigatorios"]
    escrever(a / "sast/semgrep.json", {"results": [], "errors": [], "paths": {"scanned": obrig}})
    escrever(a / "iac/status-checkov.json", status("checkov"))
    escrever(a / "iac/status-kics.json", status("kics"))
    escrever(a / "iac/checkov.json", [
        {"check_type": "dockerfile", "summary": {"passed": 10, "failed": 0}, "results": {"failed_checks": []}},
        {"check_type": "github_actions", "summary": {"passed": 5, "failed": 0}, "results": {"failed_checks": []}}])
    escrever(a / "iac/kics.json", {"queries": [], "files_scanned": 1})
    escrever(a / "dast/status.json", status("zap"))
    escrever(a / "dast/seed.json", {"seed_ok": True})
    escrever(a / "dast/usuarios.json", {"api": "10001", "ia": "10001"})
    for alvo, eps in {"api": [("POST", "/atos"), ("GET", "/atos/{id}"), ("GET", "/atos/{id}/verificacao")],
                      "ia": [("POST", "/classificar")]}.items():
        escrever(a / f"dast/zap-{alvo}.exit", "0")
        escrever(a / f"dast/zap-{alvo}-alcance.json", {"total_mensagens": 10, "urls_distintas": 3, "endpoints": [
            {"metodo": m, "caminho": c, "status": "201" if m == "POST" else "200", "mensagens": 200} for m, c in eps]})
        escrever(a / f"dast/zap-{alvo}.json", {"site": [{"@name": f"http://{alvo}", "alerts": []}]})
    return a


@pytest.fixture
def exc(tmp_path):
    caminho = tmp_path / "excecoes.yml"
    caminho.write_text("excecoes: []\n")
    return caminho


def rodar(art, exc, hoje=HOJE):
    return gate.executar(art, RAIZ / "security-policy.yml", exc, hoje)


def excecao(**kw):
    base = {"id": "EXC-T", "tipo": "risco_aceito", "categoria": "iac", "regra": "CKV_DOCKER_3",
            "alvo": "demo-ia/Dockerfile", "justificativa": "j", "evidencia": "e", "risco_residual": "r",
            "controles_compensatorios": "c", "responsavel": "b", "criada_em": "2026-11-25", "revisar_ate": "2026-12-05"}
    base.update(kw)
    return base


def com_root(art):
    escrever(art / "iac/checkov.json", [
        {"check_type": "dockerfile", "summary": {"passed": 10, "failed": 1}, "results": {"failed_checks": [
            {"check_id": "CKV_DOCKER_3", "file_path": "/demo-ia/Dockerfile", "check_name": "user"}]}},
        {"check_type": "github_actions", "summary": {"passed": 5, "failed": 0}, "results": {"failed_checks": []}}])


def test_tudo_limpo_aprova(art, exc):
    r = rodar(art, exc)
    assert r["decisao"] == "APROVADO"
    assert all(c["estado"] == gate.APROVADO for c in r["categorias"].values())


def test_achado_na_politica_reprova(art, exc):
    com_root(art)
    r = rodar(art, exc)
    assert r["decisao"] == "REPROVADO"
    assert r["categorias"]["iac"]["estado"] == gate.BLOQUEADO


def test_check_fora_da_lista_so_investiga(art, exc):
    escrever(art / "iac/checkov.json", [
        {"check_type": "dockerfile", "summary": {"passed": 1, "failed": 1}, "results": {"failed_checks": [
            {"check_id": "CKV_DOCKER_2", "file_path": "/x/Dockerfile", "check_name": "hc"}]}},
        {"check_type": "github_actions", "summary": {"passed": 1}, "results": {"failed_checks": []}}])
    r = rodar(art, exc)
    assert r["decisao"] == "APROVADO"
    assert r["categorias"]["iac"]["achados"][0]["decisao"] == gate.INVESTIGAR


def test_status_ausente_e_falha_de_analise(art, exc):
    shutil.rmtree(art / "dast")
    r = rodar(art, exc)
    assert r["decisao"] == "REPROVADO"
    assert r["categorias"]["dast"]["estado"] == gate.FALHA
    assert "ausente" in r["categorias"]["dast"]["falhas"][0]


def test_relatorio_corrompido_nao_vira_sem_achados(art, exc):
    escrever(art / "sast/semgrep.json", "{ isto não é json")
    r = rodar(art, exc)
    assert r["categorias"]["sast"]["estado"] == gate.FALHA
    assert r["decisao"] == "REPROVADO"


def test_relatorio_vazio_e_falha(art, exc):
    escrever(art / "secrets/gitleaks.json", "")
    assert rodar(art, exc)["categorias"]["secrets"]["estado"] == gate.FALHA


def test_codigo_de_saida_de_erro_e_falha(art, exc):
    escrever(art / "sca/status.json", status("trivy", exit_code=1))
    assert rodar(art, exc)["categorias"]["sca"]["estado"] == gate.FALHA


def test_historico_nao_varrido_e_falha(art, exc):
    escrever(art / "secrets/status.json", status("gitleaks", commits_varridos=0, commits_sem_merge=40, checkout_raso="false"))
    assert rodar(art, exc)["categorias"]["secrets"]["estado"] == gate.FALHA


def test_historico_parcial_e_falha(art, exc):
    escrever(art / "secrets/status.json", status("gitleaks", commits_varridos=39, commits_sem_merge=40, checkout_raso="false"))
    assert "39 de 40" in rodar(art, exc)["categorias"]["secrets"]["falhas"][0]


def test_checkout_raso_e_falha(art, exc):
    escrever(art / "secrets/status.json", status("gitleaks", commits_varridos=1, commits_sem_merge=1, checkout_raso="true"))
    assert "raso" in rodar(art, exc)["categorias"]["secrets"]["falhas"][0]


def test_sast_sem_arquivo_obrigatorio_e_falha(art, exc):
    escrever(art / "sast/semgrep.json", {"results": [], "errors": [], "paths": {"scanned": ["outro.py"]}})
    assert rodar(art, exc)["categorias"]["sast"]["estado"] == gate.FALHA


def test_dast_alvo_inacessivel_e_falha(art, exc):
    escrever(art / "dast/zap-api-alcance.json", {"total_mensagens": 0, "urls_distintas": 0, "endpoints": []})
    r = rodar(art, exc)
    assert r["categorias"]["dast"]["estado"] == gate.FALHA
    assert "não alcançou POST /atos" in r["categorias"]["dast"]["falhas"][0]


def test_dast_sem_2xx_no_fluxo_e_falha(art, exc):
    escrever(art / "dast/zap-api-alcance.json", {"endpoints": [
        {"metodo": "POST", "caminho": "/atos", "status": "400", "mensagens": 900}]})
    r = rodar(art, exc)
    assert r["categorias"]["dast"]["estado"] == gate.FALHA
    assert "2xx" in r["categorias"]["dast"]["falhas"][0]


def test_zap_que_nao_terminou_e_falha(art, exc):
    escrever(art / "dast/zap-ia.exit", "3")
    assert rodar(art, exc)["categorias"]["dast"]["estado"] == gate.FALHA


def test_alerta_dast_alto_bloqueia_e_baixo_investiga(art, exc):
    escrever(art / "dast/zap-api.json", {"site": [{"@name": "http://api:8080", "alerts": [
        {"pluginid": "40018", "alert": "SQL Injection", "riskcode": "3", "confidence": "2", "riskdesc": "High",
         "instances": [{"uri": "http://api:8080/atos", "method": "POST"}]},
        {"pluginid": "10021", "alert": "X-Content-Type-Options", "riskcode": "1", "confidence": "2", "riskdesc": "Low",
         "instances": [{"uri": "http://api:8080/atos/0193a0c0-0000-7000-8000-00000000b001", "method": "GET"}]}]}]})
    r = rodar(art, exc)
    dec = {a["regra"]: a for a in r["categorias"]["dast"]["achados"]}
    assert dec["40018"]["decisao"] == gate.BLOQUEAR
    assert dec["10021"]["decisao"] == gate.INVESTIGAR
    assert dec["10021"]["alvo"] == "api:GET /atos/{id}"


def test_excecao_especifica_libera(art, exc):
    com_root(art)
    exc.write_text(yaml.safe_dump({"excecoes": [excecao()]}))
    r = rodar(art, exc)
    assert r["decisao"] == "APROVADO"
    assert r["categorias"]["iac"]["achados"][0]["excecao"] == "EXC-T"


def test_excecao_de_outro_arquivo_nao_libera(art, exc):
    com_root(art)
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(alvo="docker/Dockerfile")]}))
    r = rodar(art, exc)
    assert r["decisao"] == "REPROVADO"
    assert "EXC-T" in r["excecoes_orfas"]


def test_excecao_vencida_bloqueia(art, exc):
    com_root(art)
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(criada_em="2026-11-01", revisar_ate="2026-11-10")]}))
    r = rodar(art, exc)
    assert r["decisao"] == "REPROVADO"
    assert r["excecoes_vencidas"] == ["EXC-T"]
    assert r["categorias"]["iac"]["achados"][0]["decisao"] == gate.BLOQUEAR


def test_excecao_vencida_bloqueia_mesmo_sem_achado_bloqueante(art, exc):
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(criada_em="2026-11-01", revisar_ate="2026-11-10")]}))
    assert rodar(art, exc)["decisao"] == "REPROVADO"


def test_excecao_incompleta_e_erro_de_configuracao(art, exc, tmp_path):
    e = excecao()
    del e["risco_residual"]
    exc.write_text(yaml.safe_dump({"excecoes": [e]}))
    assert gate.main(["--artefatos", str(art), "--politica", str(RAIZ / "security-policy.yml"), "--excecoes", str(exc),
                      "--hoje", "2026-11-28", "--saida", str(tmp_path / "r.json")]) == 2


def test_excecao_com_prazo_longo_e_recusada(art, exc):
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(revisar_ate="2027-06-01")]}))
    with pytest.raises(gate.ErroDeConfiguracao):
        rodar(art, exc)


@pytest.mark.parametrize("alvo", ["*", "demo-ia/*", "api:*", "*Dockerfile", "api:[a-z]??????", "demo-ia/Dockerfil?"])
def test_excecao_com_curinga_e_recusada(art, exc, alvo):
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(alvo=alvo)]}))
    with pytest.raises(gate.ErroDeConfiguracao):
        rodar(art, exc)


def test_curinga_preso_a_commit_e_arquivo_e_aceito(art, exc):
    escrever(art / "secrets/gitleaks.json", [{"RuleID": "generic-api-key", "File": "r.html", "StartLine": 7, "Commit": "a" * 40,
                                             "Fingerprint": "a" * 40 + ":r.html:generic-api-key:7"}])
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(tipo="falso_positivo", categoria="secrets", regra="generic-api-key",
                                                        alvo="a" * 40 + ":r.html:generic-api-key:*")]}))
    assert rodar(art, exc)["decisao"] == "APROVADO"


def test_excecao_manual_vale_ate_o_prazo(art, exc):
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(categoria="manual", regra="M-03", alvo="api inteira")]}))
    r = rodar(art, exc)
    assert r["decisao"] == "APROVADO" and r["excecoes_orfas"] == []
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(categoria="manual", regra="M-03", alvo="api inteira",
                                                        criada_em="2026-11-01", revisar_ate="2026-11-10")]}))
    assert rodar(art, exc)["decisao"] == "REPROVADO"


def test_container_root_em_execucao_bloqueia(art, exc):
    escrever(art / "dast/usuarios.json", {"api": "10001", "ia": "0"})
    r = rodar(art, exc)
    assert r["categorias"]["dast"]["estado"] == gate.BLOQUEADO
    assert r["categorias"]["dast"]["achados"][0]["regra"] == "container-root-em-execucao"


def test_usuario_do_container_nao_verificado_e_falha(art, exc):
    escrever(art / "dast/usuarios.json", {"api": "?", "ia": "10001"})
    assert rodar(art, exc)["categorias"]["dast"]["estado"] == gate.FALHA


def test_endpoint_pouco_testado_e_falha(art, exc):
    escrever(art / "dast/zap-api-alcance.json", {"endpoints": [
        {"metodo": "POST", "caminho": "/atos", "status": "201", "mensagens": 500},
        {"metodo": "GET", "caminho": "/atos/{id}", "status": "200", "mensagens": 2},
        {"metodo": "GET", "caminho": "/atos/{id}/verificacao", "status": "200", "mensagens": 200}]})
    r = rodar(art, exc)
    assert r["categorias"]["dast"]["estado"] == gate.FALHA
    assert "não foi efetivamente testado" in r["categorias"]["dast"]["falhas"][0]


def test_fail_open_explicito_converte_falha(art, exc):
    shutil.rmtree(art / "dast")
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(tipo="fail_open", categoria="dast", regra="FALHA_DE_ANALISE",
                                                        alvo="status.json ausente")]}))
    r = rodar(art, exc)
    assert r["decisao"] == "APROVADO"
    assert r["categorias"]["dast"]["falhas"][0].startswith("[fail-open EXC-T]")


def sca_com(art, vulns, enriquecimento):
    escrever(art / "sca/trivy-api.json", {"Results": [{"Type": "jar", "Class": "lang-pkgs", "Packages": [{}],
                                                        "Vulnerabilities": vulns}]})
    escrever(art / "sca/enriquecimento.json", enriquecimento)


def v(cve, sev, fix="", pkg="lib"):
    return {"VulnerabilityID": cve, "Severity": sev, "FixedVersion": fix, "PkgName": pkg, "InstalledVersion": "1"}


def test_sca_contexto_alem_da_severidade(art, exc):
    sca_com(art, [v("CVE-1", "MEDIUM"), v("CVE-2", "HIGH"), v("CVE-3", "HIGH", "2"),
                  v("CVE-4", "MEDIUM", "2"), v("CVE-5", "MEDIUM", "2"), v("CVE-6", "LOW", "2")],
            {"ok": True, "kev": ["CVE-1"], "epss": {"CVE-4": 0.5, "CVE-5": 0.01}})
    dec = {a["regra"]: a["decisao"] for a in rodar(art, exc)["categorias"]["sca"]["achados"]}
    assert dec == {"CVE-1": gate.BLOQUEAR, "CVE-2": gate.INVESTIGAR, "CVE-3": gate.BLOQUEAR,
                   "CVE-4": gate.BLOQUEAR, "CVE-5": gate.LIBERAR, "CVE-6": gate.LIBERAR}


def test_sca_sem_enriquecimento_e_falha_de_analise(art, exc):
    sca_com(art, [v("CVE-5", "CRITICAL")], {"ok": False, "erro": "timeout"})
    r = rodar(art, exc)
    assert r["categorias"]["sca"]["estado"] == gate.FALHA
    assert "KEV/EPSS" in r["categorias"]["sca"]["falhas"][0]


def test_sca_enriquecimento_ausente_e_falha_de_analise(art, exc):
    (art / "sca/enriquecimento.json").unlink()
    assert rodar(art, exc)["categorias"]["sca"]["estado"] == gate.FALHA


def test_severidade_desconhecida_nao_e_liberada(art, exc):
    sca_com(art, [v("CVE-9", "UNKNOWN", "2")], {"ok": True, "kev": [], "epss": {"CVE-9": 0.9}})
    assert rodar(art, exc)["categorias"]["sca"]["achados"][0]["decisao"] == gate.INVESTIGAR


def test_sca_pacote_do_so(art, exc):
    escrever(art / "sca/trivy-ia.json", {"Results": [
        {"Type": "python-pkg", "Class": "lang-pkgs", "Packages": [{}]},
        {"Type": "debian", "Class": "os-pkgs", "Vulnerabilities": [v("CVE-7", "HIGH", "2"), v("CVE-8", "CRITICAL", "2")]}]})
    dec = {a["regra"]: a["decisao"] for a in rodar(art, exc)["categorias"]["sca"]["achados"]}
    assert dec == {"CVE-7": gate.INVESTIGAR, "CVE-8": gate.BLOQUEAR}


def test_sca_sem_pacotes_de_linguagem_e_falha(art, exc):
    escrever(art / "sca/trivy-api.json", {"Results": [{"Type": "ubuntu", "Class": "os-pkgs"}]})
    assert rodar(art, exc)["categorias"]["sca"]["estado"] == gate.FALHA


def test_sast_contexto_do_arquivo(art, exc):
    obrig = yaml.safe_load((RAIZ / "security-policy.yml").read_text())["sast"]["cobertura_minima"]["arquivos_obrigatorios"]
    escrever(art / "sast/semgrep.json", {"errors": [], "paths": {"scanned": obrig}, "results": [
        {"check_id": "w-exposto", "path": "demo-ia/api.py", "extra": {"severity": "WARNING"}},
        {"check_id": "w-interno", "path": "ac-otc/src/main/java/X.java", "extra": {"severity": "WARNING"}},
        {"check_id": "e-teste", "path": "ref-core/src/test/java/T.java", "extra": {"severity": "ERROR"}}]})
    dec = {a["regra"]: a["decisao"] for a in rodar(art, exc)["categorias"]["sast"]["achados"]}
    assert dec == {"w-exposto": gate.BLOQUEAR, "w-interno": gate.INVESTIGAR, "e-teste": gate.INVESTIGAR}


def test_segredo_bloqueia(art, exc):
    escrever(art / "secrets/gitleaks.json", [{"RuleID": "aws-access-token", "File": "a", "StartLine": 1,
                                             "Commit": "abc", "Fingerprint": "abc:a:aws-access-token:1"}])
    assert rodar(art, exc)["categorias"]["secrets"]["estado"] == gate.BLOQUEADO


def test_resumo_traz_integridade_e_estados(art, exc):
    com_root(art)
    md = gate.resumo_markdown(rodar(art, exc))
    assert "REPROVADO" in md and "CKV_DOCKER_3" in md and "security-policy.yml" in md


def test_main_codigos_de_saida(art, exc, tmp_path):
    args = ["--artefatos", str(art), "--politica", str(RAIZ / "security-policy.yml"), "--excecoes", str(exc),
            "--hoje", "2026-11-28", "--saida", str(tmp_path / "r.json"), "--resumo", str(tmp_path / "s.md")]
    assert gate.main(args) == 0
    com_root(art)
    assert gate.main(args) == 1
    assert json.loads((tmp_path / "r.json").read_text())["decisao"] == "REPROVADO"


def test_excecoes_do_repositorio_sao_validas():
    pol = yaml.safe_load((RAIZ / "security-policy.yml").read_text())
    gate.carregar_excecoes(RAIZ / "security-exceptions.yml", pol["max_dias_excecao"])


def test_fail_open_de_outra_falha_nao_vale(art, exc):
    escrever(art / "dast/seed.json", {"seed_ok": False})
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(tipo="fail_open", categoria="dast", regra="FALHA_DE_ANALISE",
                                                        alvo="status.json ausente")]}))
    r = rodar(art, exc)
    assert r["decisao"] == "REPROVADO" and r["categorias"]["dast"]["estado"] == gate.FALHA


def test_curinga_fora_de_secrets_e_recusado(art, exc):
    exc.write_text(yaml.safe_dump({"excecoes": [excecao(categoria="iac", alvo="a" * 40 + ":x:CKV_DOCKER_3:*")]}))
    with pytest.raises(gate.ErroDeConfiguracao):
        rodar(art, exc)


def test_media_com_correcao_sem_epss_vai_para_investigacao(art, exc):
    sca_com(art, [v("CVE-10", "MEDIUM", "2")], {"ok": True, "kev": [], "epss": {}})
    assert rodar(art, exc)["categorias"]["sca"]["achados"][0]["decisao"] == gate.INVESTIGAR
