ALTER TABLE atos_registrais
    ADD COLUMN otc_certificado  BYTEA,
    ADD COLUMN otc_serial        TEXT,
    ADD COLUMN otc_fingerprint   VARCHAR(64),
    ADD COLUMN otc_doc_hash      VARCHAR(64),
    ADD COLUMN otc_subject_dn    TEXT,
    ADD COLUMN otc_emitido_em    TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE UNIQUE INDEX uq_atos_otc_fingerprint ON atos_registrais (otc_fingerprint)
    WHERE otc_fingerprint IS NOT NULL;
