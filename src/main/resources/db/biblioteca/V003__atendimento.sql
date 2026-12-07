CREATE TABLE atendimento (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    emprestimo_id INT NOT NULL,
    atendente_id INT NOT NULL,
    data DATE NOT NULL,
    CONSTRAINT fk_atendimento_emprestimo FOREIGN KEY (emprestimo_id) REFERENCES emprestimo (id)
) ENGINE=InnoDB;
