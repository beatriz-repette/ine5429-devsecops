CREATE TABLE trilha_auditoria (
    id            UUID         NOT NULL,
    operacao      VARCHAR(100) NOT NULL,
    operador_cpf  VARCHAR(11)  NOT NULL,
    serventia_id  UUID         NOT NULL,
    timestamp_utc TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    hash_anterior VARCHAR(64)  NOT NULL,
    hash_atual    VARCHAR(64)  NOT NULL,
    tabela_ref    VARCHAR(50)  NOT NULL,
    registro_id   UUID         NOT NULL,
    CONSTRAINT pk_trilha_auditoria  PRIMARY KEY (id),
    CONSTRAINT fk_trilha_serventia  FOREIGN KEY (serventia_id) REFERENCES serventias (id),
    CONSTRAINT ck_trilha_cpf        CHECK (operador_cpf  ~ '^[0-9]{11}$'),
    CONSTRAINT ck_trilha_hash_ant   CHECK (hash_anterior ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_trilha_hash_atual CHECK (hash_atual    ~ '^[0-9a-f]{64}$')
);

CREATE INDEX idx_trilha_serventia ON trilha_auditoria (serventia_id);

-- Função de imutabilidade compartilhada por todos os triggers
CREATE OR REPLACE FUNCTION fn_bloquear_modificacao()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Operação % não permitida: tabela % é imutável', TG_OP, TG_TABLE_NAME;
END;
$$;

CREATE TRIGGER tg_imutavel_serventias
    BEFORE UPDATE OR DELETE ON serventias
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_modificacao();

CREATE TRIGGER tg_imutavel_pessoas
    BEFORE UPDATE OR DELETE ON pessoas
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_modificacao();

CREATE TRIGGER tg_imutavel_atos_registrais
    BEFORE UPDATE OR DELETE ON atos_registrais
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_modificacao();

CREATE TRIGGER tg_imutavel_participantes_atos
    BEFORE UPDATE OR DELETE ON participantes_atos
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_modificacao();

CREATE TRIGGER tg_imutavel_averbacoes
    BEFORE UPDATE OR DELETE ON averbacoes
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_modificacao();

CREATE TRIGGER tg_imutavel_trilha_auditoria
    BEFORE UPDATE OR DELETE ON trilha_auditoria
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_modificacao();
