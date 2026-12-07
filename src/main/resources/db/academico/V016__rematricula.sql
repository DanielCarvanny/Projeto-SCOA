CREATE TABLE rematricula (
    matricula_id BIGINT NOT NULL,
    periodo_id BIGINT NOT NULL,
    operacao_id CHAR(36) NOT NULL,
    autor_id BIGINT NOT NULL,
    confirmada_em DATETIME(6) NOT NULL,
    PRIMARY KEY (matricula_id, periodo_id),
    UNIQUE KEY uk_rematricula_operacao (operacao_id),
    CONSTRAINT fk_rematricula_matricula FOREIGN KEY (matricula_id) REFERENCES matricula_curso (id),
    CONSTRAINT fk_rematricula_periodo FOREIGN KEY (periodo_id) REFERENCES periodo_letivo (id)
);