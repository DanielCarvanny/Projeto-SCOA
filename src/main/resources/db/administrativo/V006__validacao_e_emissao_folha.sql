ALTER TABLE operacao_folha
    DROP CHECK ck_operacao_folha_acao,
    ADD CONSTRAINT ck_operacao_folha_acao
        CHECK (acao IN ('PARAMETRO','RUBRICA','CALCULO','VALIDACAO','EMISSAO_CONSOLIDADO','EMISSAO_DEMONSTRATIVO'));

CREATE TABLE validacao_folha (
    id BIGINT NOT NULL AUTO_INCREMENT,
    competencia DATE NOT NULL,
    calculo_id BIGINT NOT NULL,
    versao_calculo INT NOT NULL,
    validador_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(200) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_validacao_folha_competencia (competencia),
    UNIQUE KEY uq_validacao_folha_calculo (calculo_id),
    UNIQUE KEY uq_validacao_folha_operacao (operacao_id),
    CONSTRAINT fk_validacao_folha_competencia FOREIGN KEY (competencia) REFERENCES competencia_folha (competencia),
    CONSTRAINT fk_validacao_folha_calculo FOREIGN KEY (competencia, calculo_id) REFERENCES calculo_folha (competencia, id),
    CONSTRAINT ck_validacao_folha_versao CHECK (versao_calculo > 0)
) ENGINE=InnoDB;

CREATE TABLE emissao_folha (
    id BIGINT NOT NULL AUTO_INCREMENT,
    validacao_id BIGINT NOT NULL,
    tipo VARCHAR(24) NOT NULL,
    funcionario_id BIGINT NULL,
    resultado_id BIGINT NULL,
    autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(200) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_emissao_folha_operacao (operacao_id),
    KEY ix_emissao_folha_validacao (validacao_id, tipo),
    CONSTRAINT fk_emissao_folha_validacao FOREIGN KEY (validacao_id) REFERENCES validacao_folha (id),
    CONSTRAINT fk_emissao_folha_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionario (id),
    CONSTRAINT fk_emissao_folha_resultado FOREIGN KEY (resultado_id) REFERENCES resultado_folha_funcionario (id),
    CONSTRAINT ck_emissao_folha_tipo CHECK (tipo IN ('CONSOLIDADO','DEMONSTRATIVO')),
    CONSTRAINT ck_emissao_folha_destino CHECK (
        (tipo = 'CONSOLIDADO' AND funcionario_id IS NULL AND resultado_id IS NULL)
        OR (tipo = 'DEMONSTRATIVO' AND funcionario_id IS NOT NULL AND resultado_id IS NOT NULL)
    )
) ENGINE=InnoDB;
