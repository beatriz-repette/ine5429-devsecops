# Pendências técnicas

Itens identificados durante a preparação da prévia (INE5448, 2026-06-30).
Ambos documentados no relatório final mas ainda não implementados.

---

## 1. Participantes do ato no hash canônico

**Problema:** o JSON canônico sobre o qual o SHA-256 é calculado (e embutido no
OTC via `OneTimeCertificateHash`) contém apenas metadados estruturais do ato:
livro, folha, termo, tipo, operador, serventia e data. Os participantes — nome e
CPF do registrado, dos pais, cônjuges, testemunhas — ficam em
`participantes_atos` e nunca entram no hash. O certificado prova a *posição* do
ato no registro, não o seu *conteúdo*. Um adversário que manipule
`participantes_atos` diretamente não quebra o certificado nem a cadeia de hashes.

**O que fazer:**
- Definir o modelo de participantes para cada tipo de ato (NASCIMENTO tem
  REGISTRADO + MAE + PAI; CASAMENTO tem CONJUGE_1 + CONJUGE_2; etc.)
- Passar uma lista de participantes junto com `DadosDoAto`
- Popular `participantes_atos` dentro de `AtoSubmissionService.submeter()`
- Incluir os participantes no JSON canônico (serialização determinística:
  ordenar por papel, depois por nome)
- Persistir o blob exato que foi hasheado junto ao ato

---

## 2. Benchmark P3 completo com HSM (ECDSA-P256 via SoftHSM2)

**Problema:** o P3 (fluxo end-to-end) usa Bouncy Castle em memória — sem
SoftHSM2. O Ed25519 não é suportado pelo PKCS#11 nessa versão do SoftHSM2
(`no such algorithm`). Os números do P3 (0,418 ms OTC-D, 0,562 ms OTC-B,
3,25 ms P3-DB) são portanto *lower bounds* sem overhead de HSM, não um
benchmark realista de produção.

**Referência:** P2 mediu ECDSA-P256 via SoftHSM2 — KEYGEN 141,9 µs (+47% vs
memória), SIGN 45,7 µs (anomalia negativa, SoftHSM2 é software).

**O que fazer:**
- Implementar variante do P3 e P3-DB usando ECDSA-P256 com o provider
  SoftHSM2 (PKCS#11) para ter latência com overhead de custódia em hardware
- Documentar a comparação Ed25519-memória vs ECDSA-P256-HSM como trade-off
  de algoritmo vs modelo de custódia
