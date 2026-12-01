# Plano do pipeline DevSecOps (CP1)

Este plano define as ferramentas de cada categoria, o desenho do gate final, os arquivos de política e de exceções e os casos escolhidos para as demonstrações exigidas pelos §4 e §5 do enunciado. Ele foi escrito depois de rodar localmente cada scanner sobre o commit `5fe7119`, de modo que as escolhas já levam em conta o comportamento real das ferramentas neste repositório.

## 1. Princípio do desenho

Os jobs de coleta executam os scanners e **não decidem nada**: cada um salva o relatório bruto da ferramenta e um `status.json` que descreve a execução (ferramenta, versão, alvo, código de saída, horário, commit). Um único job final, `security-gate`, roda com `if: always()`, baixa todos os artefatos e aplica um script versionado (`scripts/security_gate.py`) que lê a política (`security-policy.yml`) e as exceções (`security-exceptions.yml`). É esse job que reprova o pipeline. Dessa forma, um scanner que encontra problemas não interrompe a coleta dos demais, mas também não consegue "aprovar sozinho", e a decisão fica num lugar só, testável com pytest (*S-Aula3, "Quality gates"; N-Pipeline, item 9*).

O gate distingue três situações por categoria: `APROVADO` (análise válida, sem achado bloqueante), `BLOQUEADO` (análise válida com achado que viola a política) e `FALHA_DE_ANALISE` (status ausente, ferramenta que não terminou, relatório ausente, vazio, ilegível ou sem a cobertura mínima). `FALHA_DE_ANALISE` reprova por padrão (*fail closed*, N-Supply, itens 2 e 7) e só deixaria passar com uma exceção explícita do tipo `fail_open` para aquela categoria, que hoje não existe.

## 2. Ferramentas por categoria

| Categoria | Ferramenta (versão fixa por digest) | Alvo | Por quê |
| --- | --- | --- | --- |
| Secrets | Gitleaks 8.30.1 | todo o histórico do repositório (`fetch-depth: 0`, `gitleaks git`), todos os diretórios | citado em aula; varre commits e não só o estado atual, como pede o §3 |
| SCA | Trivy 0.76.2 | imagens construídas `api` (fat jar do `ref-core`) e `ia` (FastAPI) | ver 2.1 |
| SAST | Semgrep 1.185.0 | `*.java` e `*.py` de `ac-otc`, `ref-core`, `benchmark`, `demo-ia` | citado em aula; rulesets explícitos `p/java`, `p/python`, `p/owasp-top-ten` e regras locais em `.semgrep/` |
| IaC | Checkov 3.4.5 + KICS 2.2.1 | Checkov: os três Dockerfiles e `.github/workflows`; KICS: `docker-compose.yml` | ver 2.2 |
| DAST | OWASP ZAP 2.17.0 (`zap-api-scan.py`) | API `ref-core` (OpenAPI em `/v3/api-docs`) e API `ia` (`/openapi.json`), subidas no próprio job | ver 2.3 |

As versões foram escolhidas entre as publicadas há pelo menos duas semanas e são referenciadas por digest SHA-256, assim como as actions de terceiros são fixadas por SHA de commit. Isso aplica ao próprio pipeline a recomendação das aulas de não depender de tags mutáveis (*N-Supply, item 7; S-Aula1, "o pipeline também é superfície de ataque"*).

### 2.1 SCA: por que escanear imagens e não os manifestos

A primeira tentativa local foi `trivy fs` sobre o repositório. Para Maven sem lockfile, o Trivy baixa do Maven Central cada POM pai e cada BOM importado (o do Spring Boot puxa centenas), e a execução terminou em `FATAL ... 429 Too Many Requests`. Esse é exatamente o tipo de falha operacional que o §4.2 pede para não confundir com "sem vulnerabilidades". Além disso, o `requirements.txt` só lista dependências diretas e o `scipy` não tem versão, então o Trivy o ignoraria em silêncio.

Escanear as imagens resolve as duas coisas: o fat jar da `api` contém exatamente as bibliotecas que vão para runtime (sem as de escopo `test`, como Testcontainers e JUnit), e o `site-packages` da imagem `ia` contém as versões realmente instaladas, inclusive transitivas (Starlette, por exemplo) e a versão concreta do `scipy`. A imagem `app` (benchmark em lote, sem porta exposta) fica fora do SCA porque suas bibliotecas são as mesmas do `ref-core`/`ac-otc` e o resto dela é o Maven usado só para build, o que é tratado como achado de IaC. Cada execução gera também um SBOM CycloneDX por imagem, anexado como artefato, que documenta as versões analisadas.

O Trivy reporta pacotes de linguagem e do sistema operacional. A política trata os dois de forma diferente (seção 4). Para dar contexto à severidade, um script (`scripts/enriquecer_sca.py`) consulta o catálogo CISA KEV e a API EPSS da FIRST, ambos públicos e sem conta, e grava o resultado junto do relatório.

### 2.2 IaC: por que duas ferramentas

O Checkov foi citado em aula e cobre Dockerfile e workflows do GitHub Actions, mas não analisa `docker-compose.yml`. O KICS analisa compose. Usei cada um onde ele cobre, em vez de forçar um só. O Checkov OSS não atribui severidade aos checks, o que reforça a necessidade de a política classificar os checks por conta própria, em vez de copiar a classificação da ferramenta.

### 2.3 DAST: alvo, alcance e limites

O job sobe `postgres`, `api` e `ia` com `docker compose` no runner, espera os healthchecks, faz um *seed* (cria uma serventia e um ato válido por HTTP, o que também serve de teste de fumaça do fluxo) e roda o `zap-api-scan.py` contra cada especificação OpenAPI, dentro da rede do compose. Um *hook* do ZAP exporta a lista de URLs e mensagens HTTP que o ZAP de fato enviou, com método e código de resposta. O gate exige que essa lista contenha os endpoints do fluxo principal (`POST /atos`, `GET /atos/{id}`); se não contiver, o DAST é `FALHA_DE_ANALISE`, e não "sem alertas". O ZAP nunca é apontado para nada fora do runner.

Limitações já conhecidas: a aplicação não tem autenticação, então não há cobertura autenticada a demonstrar, e o ZAP também não testa autorização por objeto (BOLA/IDOR), lógica de negócio nem fluxos multiusuário. Começo pelo *API scan* (que inclui as regras ativas aplicáveis a APIs); o *full scan* com spider tradicional não acrescenta superfície numa API sem HTML.

## 3. Arquivos que compõem a decisão

- `.github/workflows/devsecops.yml`: jobs `secrets`, `sca`, `sast`, `iac`, `dast`, `gate-tests` e `security-gate`.
- `security-policy.yml`: regras por categoria (o que bloqueia, o que fica para investigar e o que é liberado), lista de checks de IaC por classe, superfície exposta para o SAST e endpoints obrigatórios do DAST.
- `security-exceptions.yml`: cada exceção tem `id`, `tipo` (`falso_positivo`, `nao_aplicavel`, `risco_aceito` ou `fail_open`), `categoria`, `regra`, `alvo` exato, `justificativa`, `evidencia`, `risco_residual`, `controles_compensatorios`, `responsavel`, `criada_em` e `revisar_ate`. Exceção vencida não vale e passa a bloquear; exceção que não casa com nenhum achado aparece como "órfã" no resumo, para ser removida.
- `scripts/security_gate.py`, `scripts/enriquecer_sca.py`, `scripts/zap_hooks.py` e testes em `tests/`.
- `.semgrep/regras-projeto.yml`: regras locais.

O resumo do gate (tabela por categoria: executou, relatório válido, bloqueantes, a investigar, exceções aplicadas) vai para o `$GITHUB_STEP_SUMMARY` e para um artefato `gate-resultado.json`.

## 4. Política (rascunho a refinar com os achados reais)

A política combina severidade com aplicabilidade e contexto (*S-Aula3, "Priorização: severidade não é risco"*):

- **Secrets:** qualquer achado do Gitleaks bloqueia. Um falso positivo só deixa de bloquear com exceção que aponte o *fingerprint* exato (commit, arquivo, regra e linha).
- **SCA:** bloqueia CVE que esteja no CISA KEV, em qualquer severidade; bloqueia CVE crítica ou alta em biblioteca de runtime com correção disponível; bloqueia CVE média com correção e EPSS ≥ 0,1. CVE alta ou crítica sem correção disponível, ou em pacote do sistema operacional da imagem base sem estar no KEV, fica como "investigar". Se o enriquecimento KEV/EPSS falhar, a regra média passa a valer para qualquer CVE média com correção, para não relaxar por falta de dado.
- **SAST:** bloqueia achado de severidade `ERROR`; bloqueia `WARNING` quando o arquivo está na superfície exposta por HTTP (`ref-core/.../api/**`, `demo-ia/api.py`); o restante fica como "investigar".
- **IaC:** bloqueia uma lista explícita de checks que representam privilégio ou exposição (container como root, imagem `latest`, permissões amplas no workflow, segredo em variável, porta publicada em todas as interfaces); `HEALTHCHECK` ausente e demais checks ficam como "investigar". No KICS, `HIGH` e `CRITICAL` bloqueiam.
- **DAST:** bloqueia alerta de risco alto com confiança média ou alta; alerta médio bloqueia quando a regra está na lista de classes relevantes para API (injeção, exposição de informação, CORS); o restante fica como "investigar". Alcance insuficiente é `FALHA_DE_ANALISE`.

## 5. Casos escolhidos para as demonstrações

**Bloqueio por violação da política (§4.1).** Os achados reais já vistos localmente (Dockerfiles rodando como root, senhas em texto no compose) estão na lista de bloqueio, de modo que a primeira execução completa do pipeline deve terminar com o `security-gate` reprovado. Não será preciso plantar nada.

**Falha operacional (§4.2).** A simulação será um PR próprio, rotulado como simulação controlada e fechado sem merge, que só muda a variável `DAST_URL_API` do job de DAST para uma porta fechada e define `SIMULACAO` para o gate imprimir o rótulo no resumo. O esperado é que o gate mostre `FALHA_DE_ANALISE` no DAST e reprove, e não "0 alertas". A ideia inicial era uma entrada `simular_falha` no `workflow_dispatch`, mas ela foi descartada porque entradas manuais que alteram o build são justamente o que o check `CKV_GHA_7` do Checkov proíbe, e esse check está na lista de bloqueio. O 429 do Trivy visto localmente é citado como exemplo real da mesma classe.

**Ciclo detectar → bloquear → corrigir → revalidar (§5).** O caso escolhido é o `CKV_DOCKER_3` em `demo-ia/Dockerfile`: o container da API de IA roda como root. É um achado real, de uma imagem que expõe uma porta HTTP, e a correção (usuário não-root) é pequena e verificável. Os demais achados serão triados e tratados antes, para que a execução vermelha do ciclo tenha esse achado como bloqueio e a execução seguinte, com a mesma política, mostre o verde.

**Exceções.** Pelo menos o falso positivo do Gitleaks (`generic-api-key` casando com `X509Certificate` em `CAKeyMaterial.java`, commit `7bf1e75`) vai virar uma exceção com evidência; outras sairão da triagem (CP4).

## 6. Ajustes após a revisão do plano

A revisão por subagente apontou riscos de evidência fraca, e o desenho foi ajustado assim:

- **SAST que não acha nada.** Com os rulesets públicos o Semgrep roda 217 regras em 50 arquivos e não acusa nada no código. Para não confundir isso com análise efetiva, o gate exige cobertura mínima (arquivos obrigatórios em `paths.scanned` e um número mínimo de regras). Além disso, criei três regras locais pertinentes ao projeto: desserialização com `joblib.load`/`pickle` sem verificação de integridade (CWE-502), campo `str` sem `max_length` em modelo Pydantic de entrada (CWE-770) e mensagem de exceção ecoada na resposta HTTP (CWE-209). A última nasceu do problema encontrado na revisão do CP0, o que aplica a ideia de transformar uma falha encontrada em teste permanente do pipeline (*S-Aula5, "Purple Team no pipeline"*).
- **DAST que só toca a validação.** No primeiro teste local, o ZAP mandou 1256 `POST /atos` e recebeu 400 em todos, porque os valores gerados a partir da especificação não eram válidos. Acrescentei exemplos válidos na especificação OpenAPI e um *replacer* do ZAP que troca os UUIDs de exemplo pelos IDs criados no *seed*. No teste seguinte, 241 requisições do scan ativo receberam 201. O gate agora exige resposta 2xx nos endpoints do fluxo (`POST /atos`, `GET /atos/{id}`, `GET /atos/{id}/verificacao`, `POST /classificar`).
- **Prova de que o controle continuou ativo.** O resumo do gate imprime o SHA-256 de `security-policy.yml`, `security-exceptions.yml` e `security_gate.py`, para comparar as execuções antes e depois da correção.
- **KICS.** A query de porta publicada em todas as interfaces é MEDIUM no KICS, por isso entra na política por ID, explicitamente.
- **Dependências do gate.** `PyYAML` e `pytest` são instalados com `--require-hashes`.

## 7. Limitações aceitas no desenho

O repositório é privado no plano gratuito, então a API do GitHub recusa *branch protection* e *rulesets* ("Upgrade to GitHub Pro or make this repository public"). O gate reprova a execução do workflow, mas o GitHub não impede tecnicamente o merge de um PR vermelho. O controle compensatório é processual: só faço merge com o `security-gate` verde, e o relatório mostra isso pelas execuções associadas a cada merge. Também por ser privado, não há upload de SARIF para a aba Security; os relatórios ficam como artefatos. Atualização (01/12/2026): o repositório ficou público e o `master` passou a exigir o `security-gate` aprovado por *branch protection*, inclusive para administradores, o que substitui o controle processual.

Para economizar minutos do Actions, o workflow roda em PR para `master`, em push no `master` e manualmente, com `concurrency` cancelando execuções antigas do mesmo ramo, cache do BuildKit para as imagens e cache do banco do Trivy.
