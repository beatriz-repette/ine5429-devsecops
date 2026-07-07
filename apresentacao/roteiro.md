# Roteiro da apresentação — PoC OTC-REF (15 min)

**Disciplina:** INE5448 (UFSC) · **Tutor:** Gustavo Zambonin (LabREC)
**Plateia:** majoritariamente não-especialista · **Demo:** vídeo gravado

**Princípio:** ficar nas **ideias grandes**, cada peça ancorada numa **analogia**.
O técnico fica na seção "Se perguntarem" (apoio opcional) — não na fala principal.
Números entre colchetes = tempo alvo acumulado.

---

## 0. Abertura + gancho (1:00) — [1:00]
- Nome, disciplina, e o tema numa frase simples: *"É sobre como deixar os
  registros da vida das pessoas — nascimento, casamento, óbito — confiáveis e
  impossíveis de adulterar, de um jeito barato o bastante pra rodar em cartório."*
- **Gancho relacionável:** *"Pensa na sua certidão de nascimento. Ela diz quem você
  é. Agora imagina alguém conseguir mudar isso num sistema, sem deixar rastro. O
  registro civil não pode permitir isso — nunca. Esse trabalho é sobre garantir,
  com matemática, que um registro é autêntico e não foi mexido."*

## 1. Por que isso importa — o problema (2:30) — [3:30]
*(devagar aqui — é o que prende a plateia não-técnica)*
- O Brasil está digitalizando os registros públicos (uma lei de 2022 criou o
  sistema eletrônico; o CNJ exige poder **rastrear cada operação**). Ou seja: tudo
  isso agora vive num sistema — e sistema é adulterável.
- **Três perguntas que todo registro digital precisa responder** (é o fio da
  apresentação — cada peça responde uma):
  1. *Como provar que um documento é autêntico* sem depender de guardar senhas por
     décadas nem de listas de "senhas canceladas"?
  2. *Como impedir que alguém edite o registro por dentro* — inclusive um
     administrador do sistema?
  3. *Quando alguém altera um registro depois* (uma correção), *como saber se é
     inofensivo ou suspeito de fraude?*
- "A gente construiu uma prova de conceito com **três peças**, uma pra cada
  pergunta."

## 2. A ideia em três peças (1:00) — [4:30]
- Slide de arquitetura, uma frase por peça (só plantar as sementes):
  1. **Um lacre único por documento.**
  2. **Um livro que não rasura.**
  3. **Um assistente que levanta a mão.**
- "Vou passar por cada uma."

## 3. Peça 1 — Certificados de Uso Único (OTC): o lacre descartável (2:30) — [7:00]
- **Analogia de entrada:** a assinatura digital tradicional é como uma assinatura
  de caneta usada por anos — se a chave vaza, é preciso **revogá-la** (avisar todo
  mundo que não vale mais) e **custodiá-la** com cuidado por décadas.
- **A ideia (Mayr et al., *One-Time Certificates*):** emite-se **um certificado
  X.509 por ato**, com o **hash SHA-256 do documento embutido** no próprio
  certificado (numa extensão crítica), com chave **Ed25519**; a **chave privada é
  descartada logo após a emissão**. Como cada chave serve a um único documento,
  **não há o que revogar nem custodiar** — some a dor de CRL/OCSP e da guarda de
  chave por décadas.
- **O que fechamos nesta versão (contribuição):** o hash passou a cobrir o
  **conteúdo** do ato — nomes, filiação, cônjuges, testemunhas — e não só os
  **metadados de posição** (livro/folha/termo). A pré-imagem exata é **persistida**,
  e qualquer verificador **reproduz o hash** do certificado a partir dela. O
  certificado prova, então, *o que o documento diz*, não só *onde ele está*.

## 4. Peça 2 — Banco imutável: o livro que não rasura (2:00) — [9:00]
- **Analogia de entrada:** um cartório escreve em livros. No digital, o perigo é
  alguém editar direto no banco de dados — inclusive um administrador.
- **Mecanismo:** PostgreSQL com **gatilhos (triggers)** que **bloqueiam UPDATE e
  DELETE** — a imutabilidade é garantida **pelo banco**, não pela aplicação. Só se
  pode **inserir**.
- **Cadeia de hash de auditoria:** cada ato grava um hash **encadeado ao do ato
  anterior** (por serventia). Alterar um elo antigo **quebra a cadeia** — e ela é
  **verificável de forma independente** (mesmo cálculo em Java e em SQL), sem
  precisar confiar no cartório.
- "É o princípio de integridade da *blockchain* — encadeamento de hash — **sem** o
  custo de uma rede de consenso distribuída."

## 5. Peça 3 — Classificador de risco: o assistente que levanta a mão (2:00) — [11:00]
- **Contexto:** um registro pode ser alterado depois — uma **averbação**. Há uma
  diferença enorme entre corrigir um erro de digitação e **trocar o nome inteiro**
  de alguém.
- **Mecanismo:** um **classificador de aprendizado de máquina** lê o texto da
  averbação e a coloca em **quatro classes de risco** (trivial, procedural,
  substantiva legítima, suspeita). Usa **TF-IDF + Random Forest**, com uma *feature*
  de **distância de edição** que separa alterações de estrutura textual parecida
  mas intenção oposta.
- **Resultado:** **99,2% de acurácia** e **recall de 100% na classe suspeita** (no
  teste, nenhuma suspeita passou como segura) — em dataset sintético. A IA **tria**;
  a **decisão final é humana**.

## 6. Vídeo da demo (2:00) — [13:00]
- Rodar o vídeo. Narrar por cima em 2-3 frases simples:
  *"A IA olha a alteração → o documento é registrado com seu lacre único → a
  alteração fica amarrada ao registro → tudo entra na corrente de auditoria."*
- Fechar com uma frase: *"tudo isso roda com um comando só."*

## 7. Dá pra fazer de verdade? Viabilidade (1:00) — [14:00]
- **A pergunta óbvia:** um certificado por documento não sai caro?
- **Medição própria:** gerar uma chave **Ed25519 custa ~35 µs**, contra **~404 ms**
  do RSA-3072 — **quatro ordens de grandeza** mais barato. Emitir um OTC por ato é
  desprezível em custo criptográfico.
- **Fluxo completo com persistência:** ~**15,6 ms por ato**, **dominado pelo
  banco**, não pela criptografia — folgado para o volume de uma serventia.
- *(Na fala, basta a mensagem "rápido e barato o bastante"; os números ficam no
  slide.)*

## 8. Fecho (1:00) — [15:00]
- Recapitular em uma frase as 3 peças respondendo às 3 perguntas.
- **Mensagem final:** *"Dá pra ter registros civis autênticos, imutáveis e
  rastreáveis com ferramentas conhecidas, sem blockchain, e barato o bastante pra
  ser real — com uma camada de IA que ajuda a pegar fraude sem tirar a decisão das
  mãos humanas."*
- "Obrigada — perguntas?"

---

## Dicas de entrega
- **Frases-âncora para decorar:** "um lacre único por documento, e a gente quebra o
  molde"; "o livro que não rasura"; "a corrente quebra e todo mundo percebe"; "a IA
  levanta a mão, o humano decide"; "leva microssegundos".
- **Se o tempo apertar:** encurte a Peça 3 (IA) e a narração do vídeo. Nunca corte
  o problema (seção 1) — é o que prende a plateia.
- **Tom:** você não precisa provar que domina cada detalhe técnico na fala. As
  analogias te dão segurança; a profundidade está reservada pro "Se perguntarem".

---

## Se perguntarem (apoio técnico — NÃO está na fala principal)

- **"Que tecnologia é o lacre?"** Um certificado X.509 com Ed25519; o "lacre" é um
  hash SHA-256 do documento embutido no certificado (extensão crítica). A chave
  privada é descartada após emitir — por isso não há revogação (CRL/OCSP).
- **"Como o banco garante imutabilidade?"** PostgreSQL com *triggers* que bloqueiam
  UPDATE/DELETE; a garantia é no banco, não na aplicação. A corrente é uma cadeia
  de hash por serventia, verificável de forma independente em Java e em SQL.
- **"O lacre inclui mesmo o conteúdo?"** Sim — nesta versão passamos a incluir os
  participantes do ato (registrado, pais, cônjuges, testemunhas) na serialização
  determinística que é hasheada, e persistimos a pré-imagem exata. Provado por
  teste: o hash recomputado (em Java e em SQL) reproduz o do certificado.
- **"Como é o classificador?"** TF-IDF + Random Forest com uma *feature* de
  distância de edição; 99,2% de acurácia, recall de 100% na classe suspeita, em
  dataset sintético. Decisão final humana.
- **"Por que não blockchain?"** A cadeia de hash dá integridade sem consenso
  distribuído — menos custo, energia e complexidade, com infraestrutura já
  conhecida pelo poder público.
- **"E o desempenho com o banco?"** ~15,6 ms por ato (~64 atos/s) numa thread —
  dominado pelo banco, não pela criptografia. Sobra pro volume de uma serventia.
- **"Faltou algo?"** Medir o fluxo com um HSM físico (custódia da chave em
  hardware) e versionar formalmente a regra de serialização do documento.
