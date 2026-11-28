CREATE TABLE bem_patrimonial (
    id BIGINT NOT NULL AUTO_INCREMENT,
    produto_id BIGINT NOT NULL,
    numero_tombo VARCHAR(64) NOT NULL,
    setor_id BIGINT NOT NULL,
    situacao VARCHAR(12) NOT NULL DEFAULT 'DISPONIVEL',
    usuario_autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(120) NOT NULL,
    operacao_id VARCHAR(97) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_bem_numero_tombo (numero_tombo),
    UNIQUE KEY uq_bem_operacao (operacao_id),
    KEY ix_bem_setor (setor_id, situacao),
    KEY ix_bem_produto (produto_id),
    CONSTRAINT fk_bem_produto FOREIGN KEY (produto_id) REFERENCES produto (id),
    CONSTRAINT ck_bem_situacao CHECK (situacao IN ('DISPONIVEL', 'BAIXADO')),
    CONSTRAINT ck_bem_tombo CHECK (numero_tombo REGEXP '^[A-Z0-9]{1,64}$')
) ENGINE=InnoDB;

CREATE TABLE transferencia_bem (
    id BIGINT NOT NULL AUTO_INCREMENT,
    bem_id BIGINT NOT NULL,
    setor_origem_id BIGINT NOT NULL,
    setor_destino_id BIGINT NOT NULL,
    usuario_autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(120) NOT NULL,
    operacao_id VARCHAR(97) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_transferencia_bem_operacao (operacao_id),
    KEY ix_transferencia_bem (bem_id, instante_utc, id),
    KEY ix_transferencia_setor_origem (setor_origem_id, instante_utc),
    KEY ix_transferencia_setor_destino (setor_destino_id, instante_utc),
    CONSTRAINT fk_transferencia_bem FOREIGN KEY (bem_id) REFERENCES bem_patrimonial (id),
    CONSTRAINT ck_transferencia_setores_diferentes CHECK (setor_origem_id <> setor_destino_id)
) ENGINE=InnoDB;

CREATE TABLE baixa_bem (
    id BIGINT NOT NULL AUTO_INCREMENT,
    bem_id BIGINT NOT NULL,
    justificativa VARCHAR(500) NOT NULL,
    usuario_autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(120) NOT NULL,
    operacao_id VARCHAR(97) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_baixa_bem (bem_id),
    UNIQUE KEY uq_baixa_operacao (operacao_id),
    CONSTRAINT fk_baixa_bem FOREIGN KEY (bem_id) REFERENCES bem_patrimonial (id),
    CONSTRAINT ck_baixa_justificativa CHECK (CHAR_LENGTH(TRIM(justificativa)) BETWEEN 10 AND 500)
) ENGINE=InnoDB;
