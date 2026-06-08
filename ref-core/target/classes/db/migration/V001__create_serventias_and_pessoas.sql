CREATE TABLE serventias (
    id        UUID         NOT NULL,
    cns       VARCHAR(6)   NOT NULL,
    nome      VARCHAR(200) NOT NULL,
    municipio VARCHAR(100) NOT NULL,
    uf        CHAR(2)      NOT NULL,
    criado_em TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_serventias     PRIMARY KEY (id),
    CONSTRAINT uq_serventias_cns UNIQUE      (cns),
    CONSTRAINT ck_serventias_cns CHECK       (cns ~ '^[0-9]{6}$'),
    CONSTRAINT ck_serventias_uf  CHECK       (uf  ~ '^[A-Z]{2}$')
);

CREATE TABLE pessoas (
    id              UUID        NOT NULL,
    nome            VARCHAR(120) NOT NULL,
    cpf             VARCHAR(11) NOT NULL,
    data_nascimento DATE        NOT NULL,
    criado_em       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_pessoas     PRIMARY KEY (id),
    CONSTRAINT uq_pessoas_cpf UNIQUE      (cpf),
    CONSTRAINT ck_pessoas_cpf CHECK       (cpf ~ '^[0-9]{11}$')
);
