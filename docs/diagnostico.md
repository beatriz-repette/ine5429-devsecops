# Diagnóstico da aplicação (CP0)

Este documento confere, direto no código e com comandos reais, os cinco requisitos verificáveis do §2 do enunciado para a PoC OTC-REF (INE5448, 2026/1) e registra a adaptação mínima feita para que o fluxo com persistência fique acessível por HTTP. A versão de partida é o commit `1a8a6d0` (último commit do histórico espelhado de `beatriz-repette/ref`, 07/07/2026).

## Requisitos do §2

**1. Interface web ou API HTTP com fluxo funcional.** Antes da adaptação, o requisito estava apenas parcialmente atendido. A única API HTTP era a FastAPI em `demo-ia/api.py` (`GET /health`, `POST /classificar`), que classifica um texto e não grava nada. O `ref-core` é uma aplicação Spring Boot, mas o `ref-core/pom.xml` não tinha `spring-boot-starter-web`, e os programas que gravam atos (`DemoIntegrada`, `P3DatabaseBenchmark`) sobem o contexto com `WebApplicationType.NONE`. Por isso foi feita a adaptação descrita abaixo. Depois dela, o fluxo `POST /atos` recebe os dados do ato, valida (Bean Validation e `ModeloParticipantes`), emite o OTC, grava em `atos_registrais`/`participantes_atos` e, por trigger, em `trilha_auditoria`; `GET /atos/{id}` e `GET /atos/{id}/verificacao` devolvem o resultado observável. A evidência está em `docs/evidencias/cp0/fluxo-http.txt`.

**2. Persistência em banco.** Atendido: PostgreSQL 16 (`docker-compose.yml`, serviço `postgres`), migrações Flyway `V001`–`V007` em `ref-core/src/main/resources/db/migration` (tabelas, triggers de imutabilidade e de cadeia de hash) e JPA com `ddl-auto: validate`. A consulta `psql` em `fluxo-http.txt` mostra o ato gravado e a linha correspondente na trilha.

**3. Dependências declaradas.** Atendido: Maven (`pom.xml` raiz com `dependencyManagement` do Spring Boot 3.3.5 e BouncyCastle 1.78.1; `ac-otc/pom.xml`, `ref-core/pom.xml`, `benchmark/pom.xml`) e pip (`demo-ia/requirements.txt`). Observação confirmada: `scipy` está sem versão fixa, e `matplotlib`/`seaborn` só servem para o script de gráficos `benchmark/resultados/gerar_graficos.py`, mas são instalados na mesma imagem da API de IA.

**4. Arquivo de infraestrutura analisável.** Atendido: `docker/Dockerfile` (imagem `app`, Maven + SoftHSM2), `demo-ia/Dockerfile` (FastAPI), `docker-compose.yml` e, após a adaptação, `docker/api.Dockerfile`. Confirmado que os dois Dockerfiles originais não têm `USER` nem `HEALTHCHECK` e usam tags mutáveis.

**5. Execução em ambiente sob controle.** Atendido: tudo sobe com `docker compose` na máquina local, e o mesmo compose será usado no runner efêmero do GitHub Actions pelo job de DAST (CP2). Nenhum serviço externo é necessário.

## Adaptação mínima (autorizada na Parte 0.3)

A adaptação se limitou a expor por HTTP o serviço que já existia (`AtoSubmissionService`), sem alterar sua lógica:

- `ref-core/pom.xml`: `spring-boot-starter-web`, `spring-boot-starter-actuator` (só `/actuator/health`, usado no healthcheck) e `springdoc-openapi-starter-webmvc-api` 2.6.0, que publica a especificação OpenAPI em `/v3/api-docs` para o ZAP fazer *API scan*. Escolhi a variante `-api`, sem Swagger UI, para não acrescentar superfície que a aplicação não precisa. O `spring-boot-maven-plugin` ganhou um `repackage` com classificador `exec`, de modo que o jar comum continua servindo de dependência para o módulo `benchmark` e o jar executável é um artefato à parte.
- `ref-core/src/main/java/br/ufsc/ref/core/api/`: `AtoController` (`POST /atos`, `GET /atos/{id}`, `GET /atos/{id}/verificacao`), `ServentiaController` (`POST /serventias`, `GET /serventias/{id}`, necessário porque um ato exige uma serventia existente e não havia como criá-la por HTTP), DTOs com Bean Validation (CPF com 11 dígitos, tamanhos iguais às colunas, datas não futuras) e um `ApiExceptionHandler` que transforma erros de regra de negócio em 400 e violações de integridade em 409 com mensagens fixas, sem ecoar a entrada nem expor mensagens do banco ou do JDK. Os demais erros seguem o formato RFC 7807 (`spring.mvc.problemdetails.enabled`), o `open-in-view` foi desligado e a página de descoberta do actuator (`/actuator`) foi desativada.
- `TrilhaAuditoriaRepository.findByRegistroId`, para devolver a entrada da cadeia de hash do ato.
- `docker/api.Dockerfile` (build multi-estágio, runtime só com JRE, usuário não-root, `HEALTHCHECK`) e o serviço `api` no compose, publicado só em `127.0.0.1:8080`.
- `AtoControllerIT`: teste de integração do fluxo HTTP (sucesso, verificação, papel inválido, serventia inexistente, corpo inválido, ato inexistente).

Não há autenticação na aplicação; isso é uma limitação conhecida, tratada na análise do DAST e no relatório. Outra limitação herdada da PoC é que a AC é gerada em memória a cada inicialização (`OtcConfig`): depois de reiniciar a API, `GET /atos/{id}/verificacao` de um ato antigo devolve `assinaturaDaAcValida: false`, porque a chave da AC mudou. Em produção a chave ficaria num HSM, como já indica o comentário em `OtcConfig`.

## Testes

Antes da adaptação: 26 testes (7 unitários em `ac-otc`, 19 de integração em `ref-core`), todos passando. Depois: 28 (os mesmos 26 mais os 2 de `AtoControllerIT`), todos passando; a saída está em `docs/evidencias/cp0/testes.txt`. Comando usado (Java 21 em container, porque a máquina local tem JDK 25):

```
docker run --rm -v "$PWD":/src -w /src -v /var/run/docker.sock:/var/run/docker.sock \
  -v ~/.m2:/root/.m2 -v ./docker-java.properties:/root/.docker-java.properties \
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal --add-host=host.docker.internal:host-gateway \
  maven:3.9-eclipse-temurin-21 mvn -B -q verify
```

Armadilha encontrada: o Testcontainers 1.19.8 (gerenciado pelo Spring Boot 3.3.5) fala com a API Docker 1.32, e o Docker Engine 29 da máquina exige no mínimo 1.40. O contorno, sem alterar o repositório, foi um `docker-java.properties` com `api.version=1.44`. Atualizar o Testcontainers fica fora do escopo deste trabalho.

## Gitleaks local (verificação antecipada da Parte 5.2)

Uma varredura local do histórico (`gitleaks git`, v8.24.2) encontrou um único alerta, `generic-api-key` em `ac-otc/.../CAKeyMaterial.java:18` no commit `7bf1e75`. O trecho é a assinatura do construtor da classe, em que o nome do parâmetro do provedor de chaves é seguido do nome do tipo do certificado X.509, e o "segredo" capturado é justamente esse nome de tipo. É um falso positivo, não uma credencial, e por isso não houve motivo para interromper o trabalho. O Gitleaks informou 36 commits varridos para um histórico de 37: o commit `cd6c9b1` só altera um PDF (diff binário), e o Gitleaks não conta commits sem diff textual.
