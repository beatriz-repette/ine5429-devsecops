CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE OR REPLACE FUNCTION fn_hash_chain_atos_registrais()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    v_hash_anterior VARCHAR(64);
    v_timestamp_str TEXT;
    v_entrada       TEXT;
    v_hash_atual    VARCHAR(64);
BEGIN
    -- Busca o hash mais recente da cadeia para esta serventia, ou genesis
    SELECT COALESCE(
        (SELECT hash_atual
         FROM trilha_auditoria
         WHERE serventia_id = NEW.serventia_id
         ORDER BY timestamp_utc DESC
         LIMIT 1),
        REPEAT('0', 64)
    ) INTO v_hash_anterior;

    -- Timestamp UTC com precisão de milissegundos (sempre 3 dígitos)
    v_timestamp_str := to_char(NEW.criado_em AT TIME ZONE 'UTC',
                               'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"');

    -- Monta a string de entrada com separador |
    v_entrada := v_hash_anterior
        || '|' || NEW.tipo_ato
        || '|' || NEW.operador_cpf
        || '|' || LOWER(NEW.serventia_id::TEXT)
        || '|' || v_timestamp_str;

    -- SHA-256 via pgcrypto
    v_hash_atual := encode(digest(v_entrada, 'sha256'), 'hex');

    INSERT INTO trilha_auditoria (
        id, operacao, operador_cpf, serventia_id,
        timestamp_utc, hash_anterior, hash_atual,
        tabela_ref, registro_id
    ) VALUES (
        gen_random_uuid(),
        NEW.tipo_ato,
        NEW.operador_cpf,
        NEW.serventia_id,
        NEW.criado_em,
        v_hash_anterior,
        v_hash_atual,
        'atos_registrais',
        NEW.id
    );

    RETURN NEW;
END;
$$;

CREATE TRIGGER tg_hash_chain_atos_registrais
    AFTER INSERT ON atos_registrais
    FOR EACH ROW EXECUTE FUNCTION fn_hash_chain_atos_registrais();
