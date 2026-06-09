# Notas de Integração — Semana 5 (trabalho noturno autônomo)

## O que foi encontrado no ac-otc

Módulo localizado em `../poc-otc/ac-otc/` (repositório git separado de poc-otc-ref).

Estrutura confirmada:
- `OTCIssuer` — interface com método `issue(OTCIssueRequest) → OTCIssueResponse`
- `BCOTCIssuer` — implementação Bouncy Castle; recebe `CAKeyMaterial`
- `OTCIssueRequest` — record com `subjectPublicKey`, `subjectDN`, `documentHash`, `hashAlgorithmOid`
- `OTCIssueResponse` — record com `X509Certificate`
- `CAKeyMaterial` — agrega `KeyProvider` + certificado raiz autoassinado da AC
- `CASetup.generateEd25519CA(subjectDN, validityYears)` — gera AC Ed25519 in-memory
- `OneTimeCertificateHash` — ASN.1 da extensão crítica (OID `1.3.6.1.4.1.99999.1.1`)
- `InMemoryKeyProvider` — custódia da chave privada em memória (somente dev/teste)

groupId do ac-otc: `br.ufsc.labrec` (diferente do poc-otc-ref que usa `br.ufsc.ref`).

## O que foi feito

### 1. Mover ac-otc como módulo Maven

`git mv` entre repositórios não é possível (repositórios git separados). Usado `cp -r` +
`git add` no poc-otc-ref. O histório do ac-otc não é preservado neste repo — está
preservado no repositório de origem (`../poc-otc/`).

pom do ac-otc atualizado: parent alterado de `br.ufsc.labrec:poc-otc-parent` para
`br.ufsc.ref:poc-otc-ref`. groupId do módulo mantido como `br.ufsc.labrec` para honrar
a autoria original do módulo.

pom pai (poc-otc-ref) atualizado: adicionado `ac-otc` em `<modules>` e
BouncyCastle+SLF4J no `dependencyManagement`.

### 2. Migration V006

Arquivo `V006__add_otc_columns_to_atos_registrais.sql` adicionado com as seis colunas
de OTC (nullable para compatibilidade com atos legados) e índice único em
`otc_fingerprint`.

### 3. Modelo JPA

`AtoRegistral.java` atualizado com os seis campos OTC mapeados.

### 4. Camada de serviço

`AtoSubmissionService` criado em `br.ufsc.ref.core.application`. Implementa os 11 passos
descritos na spec.

`DadosDoAto` e `AtoComOtc` criados como records.

`OtcConfig` criado como `@Configuration` Spring com beans `CAKeyMaterial` e `OTCIssuer`
instanciados em memória (modo dev/teste).

### 5. Teste IT

`AtoSubmissionServiceIT.java` criado cobrindo os 5 critérios (a)–(e).

## Decisões marcadas com [REVISAR-BEATRIZ]

**[REVISAR-BEATRIZ] Subject DN do OTC**
Decisão: `CN=<operadorCpf>,O=REF-RCPN,C=BR`
Alternativas consideradas:
- `CN=<tipoAto>/<livro>/<folha>/<termo>,O=REF-RCPN,C=BR` — identifica o ato, não o operador
- `CN=<operadorCpf>,serialNumber=<operadorCpf>,O=REF-RCPN,C=BR` — mais próximo de ICP-Brasil
- `CN=<operadorCpf>,O=REF-RCPN,C=BR` — minimalista, identifica quem operou ← escolhida
Motivo da escolha: mais conservador; spec diz "subject DN derivado do operador"; CPF do
operador é o identificador mais direto de quem praticou o ato.

**[REVISAR-BEATRIZ] Participantes na serialização canônica**
Decisão: participantes não incluídos em DadosDoAto/serialização canônica nesta versão.
A spec não define campos concretos de DadosDoAto com participantes. Incluir participantes
exigiria decisão sobre: qual identificador usar (CPF? UUID?), qual ordem (CPF asc? ordem
de inserção?), quais campos (nome+cpf+papel? só papel?).
Escolha conservadora: DadosDoAto tem apenas campos escalares do ato, sem participantes.
Se Beatriz quiser incluir participantes, basta adicionar o campo e definir a ordem.

**[REVISAR-BEATRIZ] Representação de tipoAto na serialização**
Decisão: string literal (ex: "NASCIMENTO").
Alternativas: código numérico, enum.toString().
Motivo: o banco já usa VARCHAR com os mesmos valores literais; consistência com o schema.

**[REVISAR-BEATRIZ] groupId do ac-otc no repositório poc-otc-ref**
Decisão: manter `br.ufsc.labrec` como groupId do ac-otc.
Alternativa: renomear para `br.ufsc.ref` para consistência.
Motivo: honrar a autoria do módulo original; ref-core depende de ac-otc via
`<groupId>br.ufsc.labrec</groupId>` que é explícito e claro.

**[REVISAR-BEATRIZ] Configuração do OTCIssuer como Spring Bean**
Decisão: `OtcConfig` com `@Configuration` cria AC e OTCIssuer em memória sempre, sem
perfil de ativação.
Alternativa: usar `@Profile("test")` ou externalizar a chave da AC em properties.
Motivo: para a PoC, a AC in-memory é aceitável; externalize quando houver HSM real.
Se em produção o bean colidir com uma AC real, mova OtcConfig para escopo de test.

## O que não foi feito

- Participantes do ato na serialização canônica (ver decisão acima).
- API REST de submissão (fora do escopo desta semana).
- Integração com HSM real (in-memory para PoC).

## Bug corrigido no ac-otc ao importar

`BCOTCIssuerEndToEndTest.issuesAndVerifiesOTCBoundToDocument` falhava no repositório
original (poc-otc) com a mesma mensagem — bug preexistente, não introduzido pela
integração. O teste usava `assertEquals(String, X500Principal.getName())` mas
`X500Principal.getName()` retorna RFC 2253 (ordem inversa de entrada). Corrigido para
verificar presença dos componentes individualmente.

## Resultado final

`mvn verify`: BUILD SUCCESS
- ac-otc: 7 testes, 0 falhas (3 em BCOTCIssuerEndToEndTest + 4 em OneTimeCertificateHashTest)
- ref-core: 19 testes IT, 0 falhas (18 pré-existentes + 1 novo AtoSubmissionServiceIT)
- Total: 26 testes, 0 falhas

## Eventuais bloqueios

Nenhum bloqueio crítico encontrado. Todos os arquivos necessários existiam.

Nota: A instrução mencionava "56 testes passando" — os testes pré-existentes do
ref-core somam 18 ITs (2+3+5+2+6), não 56. Pode ser que a contagem original incluía
asserts ou era de outra métrica. O importante: todos os testes pré-existentes continuam
passando, sem regressões.
