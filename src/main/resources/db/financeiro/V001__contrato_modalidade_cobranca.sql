CREATE TABLE contrato_financeiro (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    pessoa_id INT NOT NULL,
    aluno_id INT NULL,
    data_inicio DATE NOT NULL,
    data_fim DATE NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_contrato_pessoa UNIQUE (id, pessoa_id),
    CONSTRAINT ck_contrato_vigencia CHECK (data_fim IS NULL OR data_fim >= data_inicio),
    INDEX ix_contrato_pessoa_ativo (pessoa_id, ativo)
) ENGINE=InnoDB;

CREATE TABLE modalidade_cobranca (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    contrato_id INT NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    criterio VARCHAR(255) NULL,
    CONSTRAINT uq_modalidade_contrato UNIQUE (contrato_id),
    CONSTRAINT fk_modalidade_contrato FOREIGN KEY (contrato_id) REFERENCES contrato_financeiro (id),
    CONSTRAINT ck_modalidade_tipo CHECK (tipo IN ('CARGA_HORARIA', 'FIXA')),
    CONSTRAINT ck_modalidade_valor CHECK ((tipo = 'CARGA_HORARIA' AND valor > 0) OR (tipo = 'FIXA' AND valor >= 0))
) ENGINE=InnoDB;

CREATE TABLE cobranca (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    pessoa_id INT NOT NULL,
    contrato_id INT NULL,
    multa_id INT NULL,
    origem VARCHAR(30) NOT NULL,
    competencia VARCHAR(7) NOT NULL,
    data_vencimento DATE NOT NULL,
    valor_bruto DECIMAL(12,2) NOT NULL,
    valor_liquido DECIMAL(12,2) NOT NULL,
    saldo DECIMAL(12,2) NOT NULL,
    situacao VARCHAR(30) NOT NULL DEFAULT 'ABERTA',
    carga_horaria INT NULL,
    tarifa DECIMAL(10,2) NULL,
    CONSTRAINT fk_cobranca_contrato_pessoa FOREIGN KEY (contrato_id, pessoa_id) REFERENCES contrato_financeiro (id, pessoa_id),
    CONSTRAINT uq_cobranca_multa UNIQUE (multa_id),
    CONSTRAINT uq_cobranca_contrato_competencia UNIQUE (contrato_id, competencia, origem),
    CONSTRAINT ck_cobranca_competencia CHECK (competencia REGEXP '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    CONSTRAINT ck_cobranca_valores CHECK (valor_bruto >= 0 AND valor_liquido >= 0 AND valor_liquido <= valor_bruto AND saldo >= 0 AND saldo <= valor_liquido),
    CONSTRAINT ck_cobranca_situacao CHECK (situacao IN ('ABERTA', 'PARCIALMENTE_PAGA', 'QUITADA', 'VENCIDA', 'CANCELADA')),
    CONSTRAINT ck_cobranca_origem CHECK ((origem = 'MENSALIDADE' AND contrato_id IS NOT NULL) OR (origem = 'MULTA_BIBLIOTECA' AND multa_id IS NOT NULL)),
    CONSTRAINT ck_cobranca_quitada CHECK (situacao <> 'QUITADA' OR saldo = 0),
    CONSTRAINT ck_cobranca_carga CHECK (carga_horaria IS NULL OR carga_horaria >= 0),
    CONSTRAINT ck_cobranca_tarifa CHECK (tarifa IS NULL OR tarifa >= 0),
    INDEX ix_cobranca_pessoa_vencimento (pessoa_id, data_vencimento),
    INDEX ix_cobranca_situacao_vencimento (situacao, data_vencimento)
) ENGINE=InnoDB;
