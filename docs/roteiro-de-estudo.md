# Roteiro de estudo: como explicar o trabalho

Este roteiro resume o que cada arquivo e cada regra fazem, por que foram escolhidos, que alternativa foi descartada e que perguntas o professor pode fazer. Onde algo não veio das aulas, está marcado como conhecimento geral.

## 1. A ideia central em uma frase

Os scanners **coletam** e o gate **decide**: cada job roda uma ferramenta e publica o relatório bruto mais um `status.json`, e o job `security-gate` aplica uma política versionada, com exceções que têm prazo, distinguindo "aprovado", "bloqueado" e "falha de análise". Assim, um scanner que quebra não vira "sem vulnerabilidades", e um scanner que acha algo não aprova nem reprova sozinho (*S-Aula3, "Quality gates"; N-Supply, "fail closed"*).

## 2. A aplicação e a adaptação

A PoC OTC-REF tinha a FastAPI de classificação (sem banco) e o `ref-core` (Spring Boot com Postgres), mas o fluxo que grava no banco só rodava por linha de comando. Por isso o requisito de "API HTTP com fluxo funcional" do §2 estava incompleto. Acrescentei `spring-boot-starter-web` e controllers enxutos que chamam o serviço existente, sem alterá-lo: `POST /atos` (valida, emite o OTC e grava), `GET /atos/{id}` e `GET /atos/{id}/verificacao` (recalcula o SHA-256 da pré-imagem, confere a extensão do certificado e a assinatura da AC). O springdoc publica a especificação OpenAPI em `/v3/api-docs`, que o ZAP usa para saber quais endpoints testar.

**Pergunta provável:** "Por que mexeu na aplicação?" — Porque sem um fluxo HTTP com persistência eu não atenderia o §2 e o DAST não teria superfície relevante. A mudança foi mínima e o serviço de domínio não mudou; os 26 testes originais continuaram passando, e há 2 testes novos do fluxo HTTP.

## 3. O workflow (`.github/workflows/devsecops.yml`)

Roda em PR para o `master`, em push no `master` e manualmente. `concurrency` cancela execuções antigas do mesmo ramo para economizar minutos. No topo, `permissions: {}` tira todas as permissões do `GITHUB_TOKEN`, e cada job pede só `contents: read`. As actions de terceiros estão fixadas por SHA de commit e as imagens dos scanners por digest SHA-256, porque tags podem ser movidas por quem controla o repositório da action (*S-Aula1, "o pipeline também é superfície de ataque"; N-DevSecOps, actions maliciosas*). Escolhi versões publicadas há pelo menos duas semanas (conhecimento geral: dá tempo de a comunidade notar uma versão comprometida).

| Job | O que faz | Por que assim |
| --- | --- | --- |
| `secrets` | Gitleaks com `fetch-depth: 0` e `gitleaks git`, que percorre todos os commits; `--redact` tira o valor do segredo do relatório | o §3 pede o histórico, não só o estado atual; `fetch-depth: 0` é conhecimento geral do Actions |
| `sca` | constrói as imagens `api` e `ia`, roda `trivy image` em cada uma, gera SBOM CycloneDX e consulta CISA KEV e EPSS | ver seção 5 |
| `sast` | Semgrep com `p/java`, `p/python`, `p/owasp-top-ten` e as regras locais, só em `*.java` e `*.py` | regras compatíveis com as linguagens (§3); Dockerfiles ficam para o IaC, sem duplicar achados |
| `iac` | Checkov nos Dockerfiles e workflows; KICS no `docker-compose.yml` | o Checkov (citado em aula) não lê compose; o KICS lê |
| `dast` | sobe `postgres`, `api` e `ia` no runner, faz o *seed* e roda o ZAP API scan nas duas especificações OpenAPI | DAST só em ambiente efêmero, nunca em produção (*N-Pipeline, item 8*) |
| `gate-tests` | roda os 47 testes do gate | se o gate tiver bug, a decisão não vale |
| `security-gate` | `needs` todos, `if: always()`, baixa os artefatos e roda `scripts/security_gate.py` | é o único job que reprova o pipeline |

**Pergunta provável:** "Seus jobs ficam verdes mesmo com achados. Isso não é `continue-on-error` disfarçado?" — Os jobs de coleta não decidem nada; eles terminam com sucesso se conseguiram rodar e publicar o resultado. O enunciado permite isso desde que a decisão final preserve os bloqueios, e o `security-gate` reprova o pipeline. Se um job de coleta morrer antes de publicar o `status.json`, o gate marca `FALHA_DE_ANALISE` e reprova.

**Pergunta provável:** "E se alguém fizer merge com o gate vermelho?" — Não dá: o `master` tem *branch protection* exigindo o `security-gate` aprovado, valendo também para administradores e sem *force push*. Enquanto o repositório era privado no plano gratuito o GitHub recusava essa proteção, e o controle era processual (só merge com gate verde, verificável pelas execuções de cada merge commit); quando o repositório ficou público, a proteção foi ativada, e o PR #10 ficou no estado `BLOCKED` até o gate ser aprovado.

## 4. O gate (`scripts/security_gate.py`)

Para cada categoria, o gate primeiro valida a execução e só depois lê os achados. A validação verifica se o `status.json` existe, se a ferramenta concluiu, se o código de saída está entre os aceitos para aquela ferramenta (o Gitleaks devolve 1 quando acha segredo, o que é normal; 126 no KICS é erro), se o relatório existe, não está vazio e é JSON legível, e se houve cobertura mínima. Exemplos de cobertura mínima: o Gitleaks varreu pelo menos um commit; o Trivy encontrou pacotes `jar` na imagem `api` e `python-pkg` na `ia`; o Semgrep analisou os arquivos obrigatórios e rodou pelo menos 50 regras; o Checkov avaliou recursos de `dockerfile` e `github_actions`; o ZAP recebeu resposta 2xx em `POST /atos`, `GET /atos/{id}`, `GET /atos/{id}/verificacao` e `POST /classificar`. Qualquer falha nessa etapa vira `FALHA_DE_ANALISE`, que reprova.

Depois, cada achado recebe `BLOQUEAR`, `INVESTIGAR` ou `LIBERAR` segundo a política, e as exceções são aplicadas. O resumo vai para o `$GITHUB_STEP_SUMMARY` e para `gate-resultado.json`, junto com o SHA-256 da política, das exceções e do próprio script, o que permite provar que a regra era a mesma antes e depois da correção.

**Pergunta provável:** "Por que escrever um gate próprio em vez de usar o `--exit-code` de cada ferramenta?" — Porque o código de saída da ferramenta reproduz a classificação dela, e o enunciado pede critérios com aplicabilidade e contexto. O Checkov OSS nem atribui severidade. Além disso, o código de saída não distingue "achei vulnerabilidade" de "não consegui rodar".

**Pergunta provável:** "Como você testou o gate?" — Com 47 testes pytest que montam artefatos sintéticos: tudo limpo aprova; achado na política reprova; status ausente, relatório vazio ou corrompido, código de saída de erro, histórico não varrido, SAST sem arquivo obrigatório e DAST sem 2xx viram falha de análise; exceção específica libera; exceção de outro arquivo não libera e aparece como órfã; exceção vencida reprova mesmo sem achado; exceção sem campo, com prazo acima de 15 dias ou com alvo `*` é recusada; e há testes das regras de SCA (KEV, EPSS, pacote do SO) e de SAST (arquivo de teste, superfície exposta).

## 5. A política (`security-policy.yml`), regra por regra

- **Secrets:** todo achado bloqueia. Um segredo no histórico não se resolve apagando o commit; a resposta é revogar e rotacionar (*S-Aula3, "Secrets scanning"*). Falso positivo só sai com exceção pelo *fingerprint* exato.
- **SCA:** CVE no CISA KEV bloqueia em qualquer severidade (exploração conhecida); CRITICAL ou HIGH em biblioteca com correção bloqueia; CRITICAL ou HIGH sem correção vai para investigação (não há o que atualizar, e bloquear só ensinaria a contornar o gate); MEDIUM com correção bloqueia se o EPSS for pelo menos 0,1; se o KEV/EPSS não puder ser consultado, todo MEDIUM com correção bloqueia (regra conservadora, para a falta de dado não relaxar a política). Pacotes do sistema operacional só bloqueiam se forem CRITICAL com correção, porque dependem da imagem base (*N-Pipeline, item 9: CVSS, EPSS, KEV e contexto*).
- **Por que escanear imagens e não o `pom.xml`:** o `trivy fs` tentou baixar centenas de POMs do Maven Central e levou 429; e o `requirements.txt` não tem as dependências transitivas nem a versão do `scipy`. Na imagem estão exatamente as bibliotecas de runtime, sem as de teste.
- **SAST:** `ERROR` bloqueia; `WARNING` bloqueia se o arquivo estiver na superfície exposta por HTTP; código de teste vai para investigação. É o mesmo alerta com decisões diferentes conforme o contexto.
- **Regras locais do Semgrep (`.semgrep/regras-projeto.yml`):** desserialização com pickle sem verificar o SHA-256 (CWE-502), `str` sem limite em modelo Pydantic (CWE-770), mensagem de exceção ecoada na resposta HTTP (CWE-209) e uso de `XsltView`/SSE (vigia as exceções EXC-004/005). A terceira veio de um problema achado na revisão do CP0: falha encontrada vira teste permanente (*S-Aula5, "Purple Team no pipeline"*).
- **IaC:** lista explícita de checks que representam privilégio ou exposição (root, `latest`, SSH, permissões amplas no workflow, injeção de shell, entradas manuais que alteram o build) bloqueia; `HEALTHCHECK` ausente vai para investigação; no KICS, HIGH/CRITICAL bloqueiam, mais a query de porta em `0.0.0.0` por ID.
- **DAST:** risco alto com confiança pelo menos média bloqueia; alguns médios bloqueiam por classe (CORS permissivo, Actuator, mensagens de erro); o resto vai para investigação. Alcance insuficiente é falha de análise.
- **Exceções:** todos os campos do §4 são obrigatórios; o prazo máximo é de 15 dias (a aula fala em tickets de 10 a 15 dias); alvo genérico é recusado; exceção vencida bloqueia; exceção que não casa com nada aparece como órfã (*N-Pipeline, item 9; N-Supply, item 2*).

## 6. O DAST em detalhe

O ZAP API scan importa a especificação OpenAPI e gera requisições para cada endpoint, faz uma varredura passiva e uma ativa (injeções). No primeiro teste local, todas as 1256 requisições `POST /atos` receberam 400, porque os valores gerados não passavam na validação; o ZAP só testava a camada de validação. Corrigi em duas partes: exemplos válidos na especificação (`@Schema(example=...)`), e um *replacer* do ZAP que troca os UUIDs de exemplo pelos IDs reais criados no *seed*. Precisei tirar os exemplos das datas, porque o gerador do ZAP os formatava como `Sat Nov 28 00:00:00 UTC 2026`, e tirar os acentos, que viravam bytes inválidos. Depois disso, 241 requisições do scan ativo receberam 201, ou seja, as injeções chegaram até a emissão do OTC e a gravação no banco. O *hook* `scripts/zap_hooks.py` exporta, ao final, cada combinação de método, caminho e status com o número de mensagens e um exemplo de corpo, que é a evidência de alcance.

**Limitações para declarar:** não há autenticação, então não há cobertura autenticada; o ZAP não testa autorização por objeto (BOLA/IDOR), lógica de negócio nem fluxos multiusuário (*S-Aula5, "Exemplo integrado: falha em API"*).

## 7. As demonstrações

- **Bloqueio pela política:** execução `46198982938`, gate REPROVADO com achados reais em quatro categorias.
- **Falha operacional real:** na mesma execução, o KICS saiu com 126 (flag inexistente) e o gate mostrou `FALHA_DE_ANALISE` no IaC, não "0 achados".
- **Falha operacional simulada:** PR rotulado, fechado sem merge, que aponta o DAST para uma porta fechada (ver `docs/evidencias/`).
- **Ciclo completo:** `CKV_DOCKER_3` no `demo-ia/Dockerfile` (ver `docs/ciclo.md`).

## 7.1 O que mudou depois da auditoria final

- **Trava de controles:** um PR que altera política, exceções, scripts, testes, workflow ou `.semgrep/` só passa com o rótulo `revisao-de-controles`. Demonstrada na execução 46204246842 (PR #5 sem rótulo, reprovado). Com a *branch protection* do `master`, um push direto deixou de passar por fora; o que resta é um PR que apague o próprio passo da trava, que depende de revisão humana.
- **Histórico exigido:** o gate exige checkout não raso e `commits_varridos` igual a `git rev-list --no-merges --count HEAD` (o Gitleaks não conta merges).
- **KEV/EPSS obrigatório:** sem o enriquecimento, o SCA é falha de análise. Severidade desconhecida e MEDIUM sem EPSS vão para investigação, nunca para liberação.
- **Regressão do root:** o DAST registra o uid dos containers em execução; uid 0 bloqueia (`container-root-em-execucao`). Demonstrado no PR #6 (execução 46205969499): o Checkov aprovou, porque o Dockerfile diz `USER 10001`, mas o gate reprovou pelo uid real.
- **DAST nos parâmetros de caminho:** `scanner.injectable=19` faz o ZAP atacar segmentos de URL; o gate exige um mínimo de requisições por endpoint.
- **Exceção manual:** a EXC-009 (API sem autenticação) fica na categoria `manual`, validada só por data.

## 8. As 10 perguntas mais prováveis

1. **"Mostre um bloqueio de verdade."** Execução `46198982938`: o job `security-gate` falhou e o resumo lista os achados bloqueantes; os jobs de coleta passaram, o que mostra que quem decide é o gate.
2. **"Como você distingue falha da ferramenta de ausência de achados?"** O gate valida status, código de saída, relatório e cobertura antes de olhar achados. O caso real do KICS e a simulação do DAST mostram `FALHA_DE_ANALISE`.
3. **"A correção manteve a regra?"** Sim: o `security-policy.yml` tem o mesmo SHA-256 nas execuções vermelha e verde do ciclo, o `CKV_DOCKER_3` continua na lista de bloqueio e o Checkov continua rodando no mesmo arquivo.
4. **"Por que essa CVE crítica não bloqueou?"** As duas do `spring-webmvc` exigem `XsltView` ou SSE com fragmentos de view, que a API não usa (`grep` sem resultado). A exceção é por CVE e versão exatas e vence em 15 dias, e uma regra Semgrep bloqueante (`recurso-condicionante-de-cve-excetuada`) reprova o pipeline se alguém passar a usar esses recursos. Não é falso positivo: a biblioteca vulnerável está lá.
5. **"Qual a diferença entre falso positivo, não aplicável e risco aceito?"** Falso positivo: o Gitleaks apontou um nome de tipo Java como chave. Não aplicável: a CVE existe na versão usada, mas o recurso vulnerável não é usado. Risco aceito: a ausência de autenticação na API existe e é explorável, mas, enquanto a API só roda localmente e no CI com dados sintéticos, aceitei o risco até 13/12/2026, com responsável, controles e condição de revisão registrados (triagem, M-03).
6. **"Alguma exceção sua estava errada?"** Sim, e isso é parte do processo. Eu tinha aceitado o root na imagem de benchmark ("roda em lote, sem portas") e excetuado o alerta de Actuator do ZAP. Um revisor independente mostrou que o serviço de benchmark sobe por padrão, sem `--rm`, e grava no host como root, e que o Actuator podia ir para uma porta só local. Corrigi os dois e retirei as exceções antes do prazo. Exceção não é permanente: tem prazo justamente para ser revista.
7. **"O que o DAST alcançou?"** As duas APIs, com respostas 2xx no fluxo de submissão e consulta; o artefato `zap-api-alcance.json` lista método, caminho, status e quantidade de requisições.
8. **"O pipeline verde quer dizer que a aplicação é segura?"** Não. A API não tem autenticação, e nenhum scanner cobre autorização por objeto ou lógica de negócio. Isso está na triagem (M-03) e nas limitações.
9. **"O que a IA fez e o que você fez?"** Ver `docs/uso-de-ia.md`: o agente gerou código, pipeline e textos; eu defini o escopo e as restrições, revisei e respondo pelas decisões.
9b. **"Seu gate pode ser contornado?"** Pode, e eu digo onde: sem *branch protection*, um PR que apague o passo da trava ou um push direto no `master` passam por fora. A trava garante que nenhuma mudança nos controles passe despercebida, e as execuções ligadas a cada merge mostram que só integrei com o gate verde. A solução completa é *required check* e revisão por outra pessoa.
10. **"Como você protegeu o próprio pipeline?"** `permissions: {}` no topo e `contents: read` por job, actions por SHA, imagens por digest, `persist-credentials: false`, dependências do gate com `--require-hashes`, nenhum segredo de longo prazo (a senha do Postgres é gerada a cada execução), e o Checkov analisando o próprio workflow.
