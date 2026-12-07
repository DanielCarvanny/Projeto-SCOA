CREATE TABLE financeiro_auditoria (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    operacao VARCHAR(40) NOT NULL,
    entidade VARCHAR(40) NOT NULL,
    entidade_id INT NOT NULL,
    origem VARCHAR(30) NOT NULL DEFAULT 'FINANCEIRO',
    instante TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX ix_financeiro_auditoria_entidade (entidade, entidade_id, instante),
    INDEX ix_financeiro_auditoria_usuario (usuario_id, instante)
) ENGINE=InnoDB;
