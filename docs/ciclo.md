# Ciclo completo: detectar → bloquear → corrigir → executar novamente → verificar

**Caso:** `CKV_DOCKER_3` (Checkov) em `demo-ia/Dockerfile`. A imagem da API de classificação não definia `USER`, então o uvicorn rodava como root dentro do container que atende `POST /classificar`. É um achado real, já presente no repositório de origem (commit `1a8a6d0`), e não um caso plantado.

## 1. Detectar e bloquear

| | |
| --- | --- |
| Execução | `46199964054` (PR #2), https://github.com/beatriz-repette/ine5429-devsecops/actions/runs/46199964054 |
| Commit | `a6d95f5` |
| Resultado do gate | **REPROVADO**, com o IaC como única categoria bloqueada e um único achado bloqueante |
| Achado | `CKV_DOCKER_3`, alvo `demo-ia/Dockerfile`, motivo da política: "container sem usuário dedicado roda como root" |

Nessa execução, todos os outros achados já tinham sido corrigidos ou tratados por exceção (ver `docs/triagem.md`), justamente para que o bloqueio do ciclo fosse isolado. O Checkov apontou `CKV_DOCKER_3` em `/demo-ia/Dockerfile` e em `/docker/Dockerfile`; o segundo estava, naquele momento, coberto pela exceção EXC-007, e o primeiro reprovou o gate. Evidência: `docs/evidencias/ciclo-vermelho/` (resumo do gate, `gate-resultado.json` e a lista de falhas do Checkov).

## 2. Impacto no contexto

O container `ia` recebe texto arbitrário pela rede e carrega um modelo serializado com pickle. Se um atacante conseguisse executar código no processo (por uma falha no FastAPI ou numa biblioteca de ML, ou por um modelo adulterado, achado C-01), ele teria root dentro do container. Com root, ele poderia alterar o código e o modelo na imagem em execução, instalar ferramentas e explorar o kernel com mais facilidade para tentar escapar do container. Rodar como usuário sem privilégios não impede a falha inicial, mas limita o que ela permite fazer (princípio do menor privilégio). A correção de C-01 (verificação do SHA-256 do modelo) e esta se complementam.

## 3. Correção (commit `9baecec`)

```diff
--- a/demo-ia/Dockerfile
+++ b/demo-ia/Dockerfile
@@ COPY modelos/ modelos/
+RUN useradd --system --uid 10001 --no-create-home ia
+USER 10001
+
 EXPOSE 8000
@@ FROM ia AS graficos
+USER root
 COPY requirements-graficos.txt .
 RUN pip install --no-cache-dir -r requirements-graficos.txt
+USER 10001
```

O estágio `graficos` herda o usuário do estágio `ia`, então ele volta temporariamente a root só para instalar `matplotlib`/`seaborn` e termina de novo como 10001, o que também satisfaz o `CKV_DOCKER_8` ("o último `USER` não é root"). Como o job de gráficos grava PNGs num diretório montado do host, o compose passou a rodá-lo com o uid/gid do usuário do host (`HOST_UID`/`HOST_GID`, documentados no `.env.example`), em vez de root.

Antes de enviar, verifiquei localmente: o container `ia` sobe saudável, `id` dentro dele mostra `uid=10001(ia)`, `POST /classificar` responde, e o job de gráficos gera os PNGs.

## 4. Executar novamente e verificar

| | |
| --- | --- |
| Execução | `46200523877` (PR #2), https://github.com/beatriz-repette/ine5429-devsecops/actions/runs/46200523877 |
| Commit | `9baecec` |
| Resultado do gate | **APROVADO** |
| `CKV_DOCKER_3` em `demo-ia/Dockerfile` | avaliado e **PASSED** |

Evidência: `docs/evidencias/ciclo-verde/` (resumo do gate, `gate-resultado.json` e `checkov-ckv-docker-3.json`).

## 5. A verificação continuou ativa

A correção não desligou nada. Três fatos comprovam isso:

1. **Mesma política, mesmas exceções, mesmo gate.** O resumo das duas execuções imprime os mesmos SHA-256: `security-policy.yml` = `cfafb4d7…a7e5`, `security-exceptions.yml` = `c5080337…8ad8`, `security_gate.py` = `ca124f7d…ba49`.
2. **O diff entre os dois commits é só a correção.** `git diff a6d95f5 9baecec --stat` mostra `demo-ia/Dockerfile`, `docker-compose.yml` e `.env.example`; `git diff a6d95f5 9baecec -- security-policy.yml` é vazio. O `CKV_DOCKER_3` continua na lista `checkov_bloquear`.
3. **O Checkov continuou avaliando a regra no mesmo arquivo.** Na execução verde, `CKV_DOCKER_3` aparece nos *passed checks* de `/demo-ia/Dockerfile` (e continua *failed* em `/docker/Dockerfile`, o que mostra que a regra seguiu ativa para os outros arquivos).

## 6. Depois do ciclo

A exceção EXC-007, que cobria a mesma regra em `docker/Dockerfile`, foi contestada na revisão da triagem (o serviço `app` sobe por padrão, não é efêmero no caminho principal e grava no host como root) e acabou substituída por uma correção antes do prazo; ver `docs/progresso.md`. Isso não afeta o ciclo acima, cujas duas execuções usaram exatamente a mesma política e o mesmo arquivo de exceções.
