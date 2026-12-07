ALTER TABLE funcionario
    ADD COLUMN tipo_vinculo VARCHAR(16) NOT NULL DEFAULT 'EFETIVO',
    ADD CONSTRAINT ck_funcionario_tipo_vinculo CHECK (tipo_vinculo IN ('EFETIVO','TERCEIRIZADO'));

CREATE TABLE parametro_remuneratorio (
    id BIGINT NOT NULL AUTO_INCREMENT,
    funcionario_id BIGINT NOT NULL,
    salario_base DECIMAL(12,2) NOT NULL,
    vigente_desde DATE NOT NULL,
    vigente_ate DATE NULL,
    origem VARCHAR(200) NOT NULL,
    autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_parametro_remuneratorio_operacao (operacao_id),
    KEY ix_parametro_remuneratorio_vigencia (funcionario_id, vigente_desde, vigente_ate),
    CONSTRAINT fk_parametro_remuneratorio_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionario (id),
    CONSTRAINT ck_parametro_remuneratorio_valor CHECK (salario_base >= 0),
    CONSTRAINT ck_parametro_remuneratorio_vigencia CHECK (vigente_ate IS NULL OR vigente_ate >= vigente_desde)
) ENGINE=InnoDB;

CREATE TABLE rubrica_remuneratoria (
    id BIGINT NOT NULL AUTO_INCREMENT,
    funcionario_id BIGINT NOT NULL,
    tipo VARCHAR(12) NOT NULL,
    codigo VARCHAR(40) NOT NULL,
    descricao VARCHAR(200) NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    vigente_desde DATE NOT NULL,
    vigente_ate DATE NULL,
    origem VARCHAR(200) NOT NULL,
    autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_rubrica_remuneratoria_operacao (operacao_id),
    KEY ix_rubrica_remuneratoria_vigencia (funcionario_id, vigente_desde, vigente_ate),
    CONSTRAINT fk_rubrica_remuneratoria_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionario (id),
    CONSTRAINT ck_rubrica_remuneratoria_tipo CHECK (tipo IN ('ACRESCIMO','DESCONTO')),
    CONSTRAINT ck_rubrica_remuneratoria_valor CHECK (valor >= 0),
    CONSTRAINT ck_rubrica_remuneratoria_vigencia CHECK (vigente_ate IS NULL OR vigente_ate >= vigente_desde)
) ENGINE=InnoDB;

CREATE TABLE competencia_folha (
    competencia DATE NOT NULL,
    versao_ativa INT NOT NULL DEFAULT 0,
    validada BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (competencia),
    CONSTRAINT ck_competencia_folha_primeiro_dia CHECK (DAY(competencia) = 1),
    CONSTRAINT ck_competencia_folha_versao CHECK (versao_ativa >= 0)
) ENGINE=InnoDB;

CREATE TABLE calculo_folha (
    id BIGINT NOT NULL AUTO_INCREMENT,
    competencia DATE NOT NULL,
    versao INT NOT NULL,
    ativo BOOLEAN NOT NULL,
    autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(200) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    total_bruto DECIMAL(12,2) NOT NULL,
    total_descontos DECIMAL(12,2) NOT NULL,
    total_liquido DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_calculo_folha_versao (competencia, versao),
    UNIQUE KEY uq_calculo_folha_operacao (operacao_id),
    UNIQUE KEY uq_calculo_folha_competencia_id (competencia, id),
    CONSTRAINT fk_calculo_folha_competencia FOREIGN KEY (competencia) REFERENCES competencia_folha (competencia),
    CONSTRAINT ck_calculo_folha_versao CHECK (versao > 0),
    CONSTRAINT ck_calculo_folha_totais CHECK (total_bruto >= 0 AND total_descontos >= 0 AND total_liquido >= 0)
) ENGINE=InnoDB;

CREATE TABLE resultado_folha_funcionario (
    id BIGINT NOT NULL AUTO_INCREMENT,
    calculo_id BIGINT NOT NULL,
    funcionario_id BIGINT NOT NULL,
    pessoa_id BIGINT NOT NULL,
    elegivel BOOLEAN NOT NULL,
    motivo_exclusao VARCHAR(64) NOT NULL,
    parametro_id BIGINT NULL,
    parametro_origem VARCHAR(200) NOT NULL,
    parametro_vigente_desde DATE NULL,
    parametro_vigente_ate DATE NULL,
    salario_base DECIMAL(12,2) NOT NULL,
    total_acrescimos DECIMAL(12,2) NOT NULL,
    total_descontos DECIMAL(12,2) NOT NULL,
    bruto DECIMAL(12,2) NOT NULL,
    liquido DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_resultado_folha_funcionario (calculo_id, funcionario_id),
    CONSTRAINT fk_resultado_folha_calculo FOREIGN KEY (calculo_id) REFERENCES calculo_folha (id),
    CONSTRAINT fk_resultado_folha_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionario (id),
    CONSTRAINT fk_resultado_folha_parametro FOREIGN KEY (parametro_id) REFERENCES parametro_remuneratorio (id),
    CONSTRAINT ck_resultado_folha_elegibilidade CHECK ((elegivel = TRUE AND motivo_exclusao = '') OR (elegivel = FALSE AND motivo_exclusao <> ''))
) ENGINE=InnoDB;

CREATE TABLE resultado_folha_rubrica (
    id BIGINT NOT NULL AUTO_INCREMENT,
    resultado_id BIGINT NOT NULL,
    rubrica_id BIGINT NOT NULL,
    tipo VARCHAR(12) NOT NULL,
    codigo VARCHAR(40) NOT NULL,
    descricao VARCHAR(200) NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    origem VARCHAR(200) NOT NULL,
    vigente_desde DATE NOT NULL,
    vigente_ate DATE NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_resultado_rubrica_resultado FOREIGN KEY (resultado_id) REFERENCES resultado_folha_funcionario (id),
    CONSTRAINT fk_resultado_rubrica_origem FOREIGN KEY (rubrica_id) REFERENCES rubrica_remuneratoria (id),
    CONSTRAINT ck_resultado_rubrica_tipo CHECK (tipo IN ('ACRESCIMO','DESCONTO')),
    CONSTRAINT ck_resultado_rubrica_valor CHECK (valor >= 0)
) ENGINE=InnoDB;

CREATE TABLE operacao_folha (
    operacao_id VARCHAR(100) NOT NULL,
    acao VARCHAR(24) NOT NULL,
    competencia DATE NULL,
    funcionario_id BIGINT NULL,
    entidade_id BIGINT NULL,
    autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(200) NOT NULL,
    PRIMARY KEY (operacao_id),
    KEY ix_operacao_folha_competencia (competencia, acao),
    CONSTRAINT fk_operacao_folha_competencia FOREIGN KEY (competencia) REFERENCES competencia_folha (competencia),
    CONSTRAINT fk_operacao_folha_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionario (id),
    CONSTRAINT ck_operacao_folha_acao CHECK (acao IN ('PARAMETRO','RUBRICA','CALCULO'))
) ENGINE=InnoDB;
