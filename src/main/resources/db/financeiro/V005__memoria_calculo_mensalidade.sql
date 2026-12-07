CREATE TABLE memoria_calculo_mensalidade (
    cobranca_id INT NOT NULL PRIMARY KEY,
    contrato_id INT NOT NULL,
    competencia CHAR(7) NOT NULL,
    modalidade VARCHAR(30) NOT NULL,
    tarifa DECIMAL(12,2) NOT NULL,
    valor_base DECIMAL(12,2) NOT NULL,
    carga_horaria INT NULL,
    CONSTRAINT fk_memoria_calculo_cobranca FOREIGN KEY (cobranca_id) REFERENCES cobranca (id),
    CONSTRAINT ck_memoria_calculo_competencia CHECK (competencia REGEXP '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    CONSTRAINT ck_memoria_calculo_modalidade CHECK (modalidade IN ('CARGA_HORARIA', 'FIXA')),
    CONSTRAINT ck_memoria_calculo_valores CHECK (tarifa >= 0 AND valor_base >= 0),
    CONSTRAINT ck_memoria_calculo_carga CHECK (carga_horaria IS NULL OR carga_horaria >= 0)
) ENGINE=InnoDB;

CREATE TABLE memoria_calculo_inscricao (
    cobranca_id INT NOT NULL,
    inscricao_id INT NOT NULL,
    matricula_id INT NOT NULL,
    periodo_id INT NOT NULL,
    aluno_id INT NOT NULL,
    disciplina_id INT NOT NULL,
    carga_horaria INT NOT NULL,
    versao BIGINT NOT NULL,
    PRIMARY KEY (cobranca_id, inscricao_id),
    CONSTRAINT fk_memoria_inscricao_calculo FOREIGN KEY (cobranca_id)
        REFERENCES memoria_calculo_mensalidade (cobranca_id),
    CONSTRAINT ck_memoria_inscricao_carga CHECK (carga_horaria >= 0),
    CONSTRAINT ck_memoria_inscricao_ids CHECK (inscricao_id > 0 AND matricula_id > 0 AND periodo_id > 0 AND aluno_id > 0 AND disciplina_id > 0),
    CONSTRAINT ck_memoria_inscricao_versao CHECK (versao > 0),
    INDEX ix_memoria_calculo_inscricao (inscricao_id, versao)
) ENGINE=InnoDB;
