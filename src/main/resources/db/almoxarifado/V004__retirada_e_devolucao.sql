CREATE TABLE retirada_material (
    id BIGINT NOT NULL AUTO_INCREMENT,
    produto_id BIGINT NOT NULL,
    responsavel_id BIGINT NOT NULL,
    quantidade INT NOT NULL,
    quantidade_devolvida INT NOT NULL DEFAULT 0,
    data_retirada DATE NOT NULL,
    prazo_devolucao DATE NOT NULL,
    usuario_autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(120) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    situacao VARCHAR(12) NOT NULL DEFAULT 'ABERTA',
    PRIMARY KEY (id),
    UNIQUE KEY uq_retirada_operacao (operacao_id),
    KEY ix_retirada_responsavel_pendente (responsavel_id, situacao, prazo_devolucao),
    CONSTRAINT fk_retirada_produto FOREIGN KEY (produto_id) REFERENCES produto (id),
    CONSTRAINT ck_retirada_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_retirada_devolvida CHECK (quantidade_devolvida >= 0 AND quantidade_devolvida <= quantidade),
    CONSTRAINT ck_retirada_prazo CHECK (prazo_devolucao >= data_retirada),
    CONSTRAINT ck_retirada_situacao CHECK (situacao IN ('ABERTA', 'DEVOLVIDA'))
) ENGINE=InnoDB;

CREATE TABLE devolucao_material (
    id BIGINT NOT NULL AUTO_INCREMENT,
    retirada_id BIGINT NOT NULL,
    quantidade INT NOT NULL,
    usuario_autor_id BIGINT NOT NULL,
    instante_utc DATETIME(6) NOT NULL,
    origem VARCHAR(120) NOT NULL,
    operacao_id VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_devolucao_operacao (operacao_id),
    KEY ix_devolucao_retirada (retirada_id),
    CONSTRAINT fk_devolucao_retirada FOREIGN KEY (retirada_id) REFERENCES retirada_material (id),
    CONSTRAINT ck_devolucao_quantidade CHECK (quantidade > 0)
) ENGINE=InnoDB;
