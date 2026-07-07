# Pendências técnicas

Itens identificados durante a preparação da prévia (INE5448, 2026-06-30).

---

## 1. Participantes do ato no hash canônico — ✅ RESOLVIDO (2026-07-07)

**Era:** o JSON canônico sobre o qual o SHA-256 é calculado (e embutido no OTC via
`OneTimeCertificateHash`) continha apenas metadados estruturais do ato (livro,
folha, termo, tipo, operador, serventia, data). Os participantes ficavam só em
`participantes_atos` e nunca entravam no hash — o certificado provava a *posição*
do ato, não o seu *conteúdo*.

**Feito:**
- `ModeloParticipantes` define os papéis obrigatórios/admitidos por tipo de ato
  (NASCIMENTO → REGISTRADO + MAE; CASAMENTO → CONJUGE_1 + CONJUGE_2; etc.),
  validado antes da emissão do OTC.
- `DadosDoAto` recebe uma lista de `ParticipanteInput`.
- `CanonicalAto` serializa ato + participantes de forma determinística (ordenados
  por papel, nome, cpf) — mesma rotina usada por serviço, demo e benchmark.
- `AtoSubmissionService.submeter()` popula `participantes_atos` (find-or-create de
  `Pessoa` por CPF) e persiste a pré-imagem exata na coluna `otc_doc_canonical`
  (migração V007).
- Teste de integração e verificação em SQL (pgcrypto) comprovam que o SHA-256 do
  blob persistido reproduz o hash embutido no OTC.

**Efeito colateral medido:** o P3-DB subiu de ~3,25 ms (308 atos/s) para ~15,6 ms
(64 atos/s), pois o fluxo passou a persistir participantes e a pré-imagem. O banco
continua dominando a latência.

---

## 2. Benchmark P3 completo com HSM (ECDSA-P256 via SoftHSM2) — pendente

**Problema:** o P3 (fluxo end-to-end) usa Bouncy Castle em memória — sem SoftHSM2.
O Ed25519 não é suportado pelo PKCS#11 nessa versão do SoftHSM2 (`no such
algorithm`). Os números do P3 são *lower bounds* sem overhead de HSM.

**Estimativa atual (documentada no relatório):** o P2 mediu ECDSA-P256 via SoftHSM2
— KEYGEN 141,9 µs (+47% vs. memória); um HSM físico ainda somaria latência de
transporte. Serve de ordem de grandeza enquanto o P3 com HSM não é medido.

**O que fazer:**
- Implementar variante do P3 e P3-DB usando ECDSA-P256 com o provider SoftHSM2
  (PKCS#11) para ter latência com overhead de custódia em hardware.
- Documentar a comparação Ed25519-memória vs. ECDSA-P256-HSM como trade-off de
  algoritmo vs. modelo de custódia.
