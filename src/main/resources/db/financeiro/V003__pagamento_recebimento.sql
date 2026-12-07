CREATE TABLE pagamento (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cobranca_id INT NOT NULL,
    data_pagamento DATE NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    forma VARCHAR(20) NOT NULL,
    comprovante VARCHAR(120) NOT NULL,
    responsavel_id INT NOT NULL,
    CONSTRAINT fk_pagamento_cobranca FOREIGN KEY (cobranca_id) REFERENCES cobranca (id),
    CONSTRAINT uq_pagamento_comprovante UNIQUE (forma, comprovante),
    CONSTRAINT ck_pagamento_valor CHECK (valor > 0),
    CONSTRAINT ck_pagamento_forma CHECK (forma IN ('BOLETO', 'PIX', 'CARTAO', 'DINHEIRO')),
    INDEX ix_pagamento_cobranca_data (cobranca_id, data_pagamento)
) ENGINE=InnoDB;
