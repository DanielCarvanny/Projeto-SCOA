CREATE TABLE setor (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(40) NOT NULL,
    nome VARCHAR(160) NOT NULL,
    descricao VARCHAR(500) NOT NULL DEFAULT '',
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_setor_codigo UNIQUE (codigo)
) ENGINE=InnoDB;

CREATE TABLE centro_custo (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(40) NOT NULL,
    nome VARCHAR(160) NOT NULL,
    setor_id BIGINT NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_centro_custo_codigo UNIQUE (codigo),
    KEY ix_centro_custo_setor (setor_id),
    CONSTRAINT fk_centro_custo_setor FOREIGN KEY (setor_id) REFERENCES setor (id)
) ENGINE=InnoDB;

CREATE TABLE funcionario (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pessoa_id BIGINT NOT NULL,
    centro_custo_id BIGINT NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_funcionario_pessoa UNIQUE (pessoa_id),
    KEY ix_funcionario_centro_custo (centro_custo_id),
    CONSTRAINT fk_funcionario_centro_custo FOREIGN KEY (centro_custo_id) REFERENCES centro_custo (id)
) ENGINE=InnoDB;

CREATE TABLE recurso (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(40) NOT NULL,
    nome VARCHAR(160) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uq_recurso_codigo UNIQUE (codigo)
) ENGINE=InnoDB;
