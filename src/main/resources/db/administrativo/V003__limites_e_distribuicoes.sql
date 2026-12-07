CREATE TABLE limite_recurso (
    recurso_id BIGINT NOT NULL,
    quantidade_maxima INT NOT NULL,
    usuario_autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    PRIMARY KEY (recurso_id),
    UNIQUE KEY uq_limite_recurso_operacao (operacao_id),
    CONSTRAINT fk_limite_recurso_recurso FOREIGN KEY (recurso_id) REFERENCES recurso (id),
    CONSTRAINT ck_limite_recurso_quantidade CHECK (quantidade_maxima > 0)
) ENGINE=InnoDB;

CREATE TABLE distribuicao_recurso (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recurso_id BIGINT NOT NULL,
    centro_origem_id BIGINT NOT NULL,
    centro_destino_id BIGINT NOT NULL,
    quantidade INT NOT NULL,
    estado VARCHAR(12) NOT NULL DEFAULT 'SOLICITADA',
    solicitante_id BIGINT NOT NULL,
    instante_solicitacao_utc DATETIME(6) NOT NULL,
    operacao_solicitacao_id VARCHAR(100) NOT NULL,
    decisor_id BIGINT NULL,
    instante_decisao_utc DATETIME(6) NULL,
    resultado_decisao VARCHAR(12) NULL,
    justificativa_decisao VARCHAR(500) NOT NULL DEFAULT '',
    operacao_decisao_id VARCHAR(100) NULL,
    executor_id BIGINT NULL,
    instante_execucao_utc DATETIME(6) NULL,
    operacao_execucao_id VARCHAR(100) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_distribuicao_solicitacao_operacao (operacao_solicitacao_id),
    UNIQUE KEY uq_distribuicao_decisao_operacao (operacao_decisao_id),
    UNIQUE KEY uq_distribuicao_execucao_operacao (operacao_execucao_id),
    KEY ix_distribuicao_recurso_estado (recurso_id, estado),
    KEY ix_distribuicao_centros (centro_origem_id, centro_destino_id),
    CONSTRAINT fk_distribuicao_recurso FOREIGN KEY (recurso_id) REFERENCES recurso (id),
    CONSTRAINT fk_distribuicao_centro_origem FOREIGN KEY (centro_origem_id) REFERENCES centro_custo (id),
    CONSTRAINT fk_distribuicao_centro_destino FOREIGN KEY (centro_destino_id) REFERENCES centro_custo (id),
    CONSTRAINT ck_distribuicao_centros_diferentes CHECK (centro_origem_id <> centro_destino_id),
    CONSTRAINT ck_distribuicao_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_distribuicao_estado CHECK (estado IN ('SOLICITADA','APROVADA','RECUSADA','EXECUTADA')),
    CONSTRAINT ck_distribuicao_decisao CHECK (resultado_decisao IS NULL OR resultado_decisao IN ('APROVADA','RECUSADA')),
    CONSTRAINT ck_distribuicao_fluxo CHECK (
        (estado='SOLICITADA' AND decisor_id IS NULL AND instante_decisao_utc IS NULL
            AND resultado_decisao IS NULL AND operacao_decisao_id IS NULL
            AND executor_id IS NULL AND instante_execucao_utc IS NULL AND operacao_execucao_id IS NULL)
        OR (estado='APROVADA' AND decisor_id IS NOT NULL AND instante_decisao_utc IS NOT NULL
            AND resultado_decisao='APROVADA' AND operacao_decisao_id IS NOT NULL
            AND executor_id IS NULL AND instante_execucao_utc IS NULL AND operacao_execucao_id IS NULL)
        OR (estado='RECUSADA' AND decisor_id IS NOT NULL AND instante_decisao_utc IS NOT NULL
            AND resultado_decisao='RECUSADA' AND operacao_decisao_id IS NOT NULL
            AND executor_id IS NULL AND instante_execucao_utc IS NULL AND operacao_execucao_id IS NULL)
        OR (estado='EXECUTADA' AND decisor_id IS NOT NULL AND instante_decisao_utc IS NOT NULL
            AND resultado_decisao='APROVADA' AND operacao_decisao_id IS NOT NULL
            AND executor_id IS NOT NULL AND instante_execucao_utc IS NOT NULL AND operacao_execucao_id IS NOT NULL)
    )
) ENGINE=InnoDB;

CREATE TABLE operacao_distribuicao (
    operacao_id VARCHAR(100) NOT NULL,
    acao VARCHAR(24) NOT NULL,
    recurso_id BIGINT NULL,
    distribuicao_id BIGINT NULL,
    centro_origem_id BIGINT NULL,
    centro_destino_id BIGINT NULL,
    quantidade INT NULL,
    quantidade_maxima INT NULL,
    usuario_id BIGINT NOT NULL,
    resultado VARCHAR(12) NULL,
    justificativa VARCHAR(500) NOT NULL DEFAULT '',
    instante_utc DATETIME(6) NOT NULL,
    PRIMARY KEY (operacao_id),
    KEY ix_operacao_distribuicao_id (distribuicao_id),
    CONSTRAINT fk_operacao_limite_recurso FOREIGN KEY (recurso_id) REFERENCES recurso (id),
    CONSTRAINT fk_operacao_distribuicao FOREIGN KEY (distribuicao_id) REFERENCES distribuicao_recurso (id),
    CONSTRAINT ck_operacao_distribuicao_acao CHECK (acao IN ('LIMITE','SOLICITACAO','APROVACAO','RECUSA','EXECUCAO')),
    CONSTRAINT ck_operacao_distribuicao_referencia CHECK (
        (acao='LIMITE' AND recurso_id IS NOT NULL AND distribuicao_id IS NULL
            AND quantidade_maxima IS NOT NULL AND quantidade_maxima > 0)
        OR (acao='SOLICITACAO' AND recurso_id IS NOT NULL AND distribuicao_id IS NOT NULL
            AND centro_origem_id IS NOT NULL AND centro_destino_id IS NOT NULL
            AND quantidade IS NOT NULL AND quantidade > 0)
        OR (acao IN ('APROVACAO','RECUSA','EXECUCAO') AND recurso_id IS NULL AND distribuicao_id IS NOT NULL)
    )
) ENGINE=InnoDB;
