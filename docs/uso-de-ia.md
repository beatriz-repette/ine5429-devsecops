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

## Subagentes usados

| Momento | Finalidade |
| --- | --- |

## Fontes e documentação de terceiros

| Fonte | Uso |
| --- | --- |
| Notas de aula e slides do Prof. Jean E. Martina (INE5429, aulas 1 a 5) | base conceitual da política, do gate e da análise |
| Documentação do springdoc-openapi (conhecimento geral) | publicação da especificação OpenAPI |
