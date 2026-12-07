CREATE TABLE documento_cobranca (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cobranca_id INT NOT NULL,
    codigo_barras VARCHAR(120) NOT NULL,
    data_emissao DATE NOT NULL,
    data_vencimento DATE NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    natureza VARCHAR(20) NOT NULL,
    CONSTRAINT fk_documento_cobranca FOREIGN KEY (cobranca_id) REFERENCES cobranca (id),
    CONSTRAINT uq_documento_codigo_barras UNIQUE (codigo_barras),
    CONSTRAINT ck_documento_datas CHECK (data_vencimento >= data_emissao),
    CONSTRAINT ck_documento_valor CHECK (valor >= 0),
    CONSTRAINT ck_documento_natureza CHECK (natureza IN ('REAL', 'DEMONSTRATIVO')),
    INDEX ix_documento_cobranca_emissao (cobranca_id, data_emissao)
) ENGINE=InnoDB;
