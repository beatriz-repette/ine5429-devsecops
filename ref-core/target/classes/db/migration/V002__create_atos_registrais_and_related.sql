CREATE TABLE atos_registrais (
    id            UUID         NOT NULL,
    serventia_id  UUID         NOT NULL,
    tipo_ato      VARCHAR(50)  NOT NULL,
    livro         VARCHAR(20)  NOT NULL,
    folha         VARCHAR(10)  NOT NULL,
    termo         VARCHAR(10)  NOT NULL,
    data_ato      DATE         NOT NULL,
    operador_cpf  VARCHAR(11)  NOT NULL,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_atos_registrais          PRIMARY KEY (id),
    CONSTRAINT fk_atos_serventia           FOREIGN KEY (serventia_id) REFERENCES serventias (id),
    CONSTRAINT ck_atos_operador_cpf        CHECK (operador_cpf ~ '^[0-9]{11}$'),
    CONSTRAINT ck_atos_tipo                CHECK (tipo_ato IN (
        'NASCIMENTO', 'CASAMENTO', 'OBITO', 'RECONHECIMENTO_FILIACAO', 'ADOCAO'
    ))
);

CREATE INDEX idx_atos_serventia ON atos_registrais (serventia_id);

CREATE TABLE participantes_atos (
    id         UUID         NOT NULL,
    ato_id     UUID         NOT NULL,
    pessoa_id  UUID         NOT NULL,
    papel      VARCHAR(50)  NOT NULL,
    criado_em  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_participantes_atos        PRIMARY KEY (id),
    CONSTRAINT fk_participantes_ato         FOREIGN KEY (ato_id)    REFERENCES atos_registrais (id),
    CONSTRAINT fk_participantes_pessoa      FOREIGN KEY (pessoa_id) REFERENCES pessoas (id),
    CONSTRAINT uq_participantes_ato_pessoa_papel UNIQUE (ato_id, pessoa_id, papel),
    CONSTRAINT ck_participantes_papel       CHECK (papel IN (
        'REGISTRADO', 'MAE', 'PAI', 'CONJUGE_1', 'CONJUGE_2', 'FALECIDO', 'TESTEMUNHA'
    ))
);

CREATE INDEX idx_participantes_ato    ON participantes_atos (ato_id);
CREATE INDEX idx_participantes_pessoa ON participantes_atos (pessoa_id);

CREATE TABLE averbacoes (
    id               UUID         NOT NULL,
    ato_id           UUID         NOT NULL,
    tipo_averbacao   VARCHAR(100) NOT NULL,
    descricao        TEXT         NOT NULL,
    operador_cpf     VARCHAR(11)  NOT NULL,
    data_averbacao   DATE         NOT NULL,
    criado_em        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_averbacoes              PRIMARY KEY (id),
    CONSTRAINT fk_averbacoes_ato          FOREIGN KEY (ato_id) REFERENCES atos_registrais (id),
    CONSTRAINT ck_averbacoes_operador_cpf CHECK (operador_cpf ~ '^[0-9]{11}$')
);

CREATE INDEX idx_averbacoes_ato ON averbacoes (ato_id);
