CREATE TABLE obra (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    codigo INT NOT NULL,
    titulo VARCHAR(255) NOT NULL,
    ano_publicacao INT NOT NULL,
    CONSTRAINT uq_obra_codigo UNIQUE (codigo)
) ENGINE=InnoDB;

CREATE TABLE autor (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE autor_obra (
    autor_id INT NOT NULL,
    obra_id INT NOT NULL,
    CONSTRAINT pk_autor_obra PRIMARY KEY (autor_id, obra_id),
    CONSTRAINT fk_autor_obra_autor FOREIGN KEY (autor_id) REFERENCES autor (id),
    CONSTRAINT fk_autor_obra_obra FOREIGN KEY (obra_id) REFERENCES obra (id)
) ENGINE=InnoDB;

CREATE TABLE exemplar (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    numero_tombo VARCHAR(60) NOT NULL,
    disponivel BOOLEAN NOT NULL DEFAULT TRUE,
    obra_id INT NOT NULL,
    CONSTRAINT uq_exemplar_tombo UNIQUE (numero_tombo),
    CONSTRAINT fk_exemplar_obra FOREIGN KEY (obra_id) REFERENCES obra (id)
) ENGINE=InnoDB;
