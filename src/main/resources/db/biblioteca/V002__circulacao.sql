CREATE TABLE emprestimo (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    exemplar_id INT NOT NULL,
    pessoa_id INT NOT NULL,
    data_emprestimo DATE NOT NULL,
    data_devolucao DATE NOT NULL,
    data_devolucao_real DATE NULL,
    CONSTRAINT fk_emprestimo_exemplar FOREIGN KEY (exemplar_id) REFERENCES exemplar (id),
    CONSTRAINT ck_emprestimo_datas CHECK (data_devolucao >= data_emprestimo)
) ENGINE=InnoDB;

CREATE TABLE reserva (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    obra_id INT NOT NULL,
    pessoa_id INT NOT NULL,
    data_reserva DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ATIVA',
    CONSTRAINT fk_reserva_obra FOREIGN KEY (obra_id) REFERENCES obra (id),
    CONSTRAINT ck_reserva_status CHECK (status IN ('ATIVA'))
) ENGINE=InnoDB;

CREATE TABLE multa (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    emprestimo_id INT NOT NULL,
    pessoa_id INT NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    data DATE NOT NULL,
    CONSTRAINT fk_multa_emprestimo FOREIGN KEY (emprestimo_id) REFERENCES emprestimo (id),
    CONSTRAINT ck_multa_tipo CHECK (tipo IN ('ATRASO', 'DANO')),
    CONSTRAINT ck_multa_valor CHECK (valor > 0)
) ENGINE=InnoDB;

CREATE TABLE renovacao (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    emprestimo_id INT NOT NULL,
    data_anterior DATE NOT NULL,
    data_nova DATE NOT NULL,
    data_renovacao DATE NOT NULL,
    CONSTRAINT fk_renovacao_emprestimo FOREIGN KEY (emprestimo_id) REFERENCES emprestimo (id),
    CONSTRAINT ck_renovacao_datas CHECK (data_nova >= data_anterior)
) ENGINE=InnoDB;

CREATE TABLE aviso (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    emprestimo_id INT NOT NULL,
    pessoa_id INT NOT NULL,
    data_vencimento DATE NOT NULL,
    data_aviso DATE NOT NULL,
    resultado VARCHAR(60) NOT NULL,
    CONSTRAINT fk_aviso_emprestimo FOREIGN KEY (emprestimo_id) REFERENCES emprestimo (id)
) ENGINE=InnoDB;
