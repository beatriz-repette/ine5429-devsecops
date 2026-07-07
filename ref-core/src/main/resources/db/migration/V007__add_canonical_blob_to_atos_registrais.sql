-- Persiste o blob canônico exato (JSON determinístico do ato + participantes)
-- que foi hasheado e embutido no OTC. Guardar a pré-imagem permite a qualquer
-- verificador reproduzir o SHA-256 anos depois, sem depender de reconstruir a
-- serialização. Nullable porque atos anteriores à V007 não têm o blob.
ALTER TABLE atos_registrais
    ADD COLUMN otc_doc_canonical BYTEA;

COMMENT ON COLUMN atos_registrais.otc_doc_canonical IS
    'Pré-imagem exata (JSON canônico do ato + participantes) sobre a qual o SHA-256 do OTC foi calculado.';
