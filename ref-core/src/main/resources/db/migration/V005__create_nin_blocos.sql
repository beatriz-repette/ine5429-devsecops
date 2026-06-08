CREATE TABLE nin_blocos (
    id             UUID        NOT NULL,
    serventia_id   UUID        NOT NULL,
    tipo_ato       VARCHAR(50) NOT NULL,
    numero_inicio  BIGINT      NOT NULL,
    numero_fim     BIGINT      NOT NULL,
    alocado_em     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_nin_blocos              PRIMARY KEY (id),
    CONSTRAINT fk_nin_blocos_serventia    FOREIGN KEY (serventia_id) REFERENCES serventias (id),
    CONSTRAINT ck_nin_blocos_tipo         CHECK (tipo_ato IN (
        'NASCIMENTO', 'CASAMENTO', 'OBITO', 'RECONHECIMENTO_FILIACAO', 'ADOCAO'
    )),
    CONSTRAINT ck_nin_blocos_intervalo    CHECK (numero_fim >= numero_inicio),
    CONSTRAINT ck_nin_blocos_inicio_pos   CHECK (numero_inicio > 0)
);

CREATE INDEX idx_nin_blocos_serventia ON nin_blocos (serventia_id);

CREATE TRIGGER tg_imutavel_nin_blocos
    BEFORE UPDATE OR DELETE ON nin_blocos
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_modificacao();
