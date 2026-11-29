# Registro de uso de IA

Este registro atende ao §2 e ao §6 (item 6) do enunciado e à Resolução Normativa 217/2025/CUn da UFSC, que exige a declaração do uso de inteligência artificial em trabalhos acadêmicos.

## Ferramenta e modo de uso

O trabalho foi feito com o Claude Code (Anthropic), modelo Claude Opus 5.5 (`claude-opus-5-5`), entre 28/11/2026 e 01/12/2026, em modo agêntico, conforme orientação do professor. Eu escrevi as instruções iniciais (objetivo, restrições, contextualização com as aulas e plano sugerido), e o agente executou o diagnóstico, a adaptação da aplicação, o pipeline, o gate, a triagem, as demonstrações e a primeira versão do relatório. Revisões intermediárias foram feitas por subagentes de contexto limpo (descritos abaixo). A revisão humana final, a decisão de entrega e a responsabilidade pelas decisões de segurança são minhas.

A aplicação de base (PoC OTC-REF, INE5448, 2026/1) também foi desenvolvida por mim com apoio de IA, como declarado no relatório daquela disciplina.

## O que foi gerado, reutilizado ou escrito por mim

| Item | Origem |
| --- | --- |
| Instruções, restrições e plano inicial | escritos por mim |
| Adaptação HTTP do `ref-core` (`api/`, `docker/api.Dockerfile`, serviço `api`) | gerados pelo agente sobre o código existente da PoC |
| Workflow `.github/workflows/devsecops.yml` | gerado pelo agente; nenhuma esteira pronta de terceiros foi copiada. As actions usadas (checkout, upload/download-artifact, cache, setup-python, setup-buildx, bake) são blocos oficiais invocados pelo workflow, fixados por SHA |
| `scripts/security_gate.py`, `tests/test_security_gate.py`, `scripts/enriquecer_sca.py`, `scripts/escrever_status.py`, `scripts/dast_scan.sh`, `scripts/zap_hooks.py` | gerados pelo agente |
| `security-policy.yml`, `security-exceptions.yml`, `.semgrep/regras-projeto.yml` | gerados pelo agente a partir dos critérios das aulas e dos achados reais; as decisões de cada exceção são minhas como responsável |
| Correções na aplicação (dependências, Dockerfiles, compose, `demo-ia/api.py`, `application.yml`) | geradas pelo agente |
| Documentação em `docs/` e relatório em `entrega/relatorio/` | primeira versão gerada pelo agente; revisão final minha |
| Rulesets `p/java`, `p/python`, `p/owasp-top-ten` | de terceiros (registro público do Semgrep), usados sem modificação |
| Regras do Gitleaks, Trivy, Checkov, KICS e ZAP | padrão das ferramentas, sem modificação |

## Subagentes usados

| Momento | Finalidade |
| --- | --- |
| CP0 | revisor de contexto limpo do diagnóstico e da adaptação HTTP; reproduziu o fluxo com docker compose, rodou os testes e apontou o vazamento de mensagens internas no tratamento de erros (corrigido e transformado em regra Semgrep) |
| CP1 | revisor do plano; apontou o risco de SAST sem achados, DAST só na camada de validação e falta de prova de que a regra continuou ativa (todos incorporados) |
| CP7 | seis auditores finais em paralelo, um por critério de avaliação e um para entrega e uso de IA; apontaram, entre outros, a possibilidade de um PR alterar a própria política, o histórico do Gitleaks não exigido por inteiro, a falta do KEV/EPSS relaxando a política, endpoints com parâmetro de caminho não atacados pelo DAST e contagens erradas na triagem; tudo foi corrigido antes da entrega; uma segunda rodada nos critérios abaixo de 90% levou a restringir curingas e *fail-open*, ampliar a trava aos scripts, instalar correções do Debian e demonstrar no CI a regressão do usuário root |
| CP4 | "advogado do diabo" da triagem; contestou as exceções e levou à substituição de duas delas (root na imagem de benchmark, Actuator) por correções, à retirada das senhas padrão e à redução do prazo das exceções |

## Fontes e documentação de terceiros

| Fonte | Uso |
| --- | --- |
| Notas de aula e slides do Prof. Jean E. Martina (INE5429, aulas 1 a 5) | base conceitual da política, do gate e da análise |
| Documentação do springdoc-openapi (conhecimento geral) | publicação da especificação OpenAPI |
| Documentação oficial do Gitleaks, Trivy, Semgrep, Checkov, KICS e OWASP ZAP (opções de linha de comando, formato JSON, hooks e replacer do ZAP) | configuração dos jobs e do parser do gate |
| Catálogo CISA KEV e API EPSS da FIRST | enriquecimento das CVEs do SCA |
| NVD (descrições das CVEs) | análise de aplicabilidade na triagem |
