USE scoa_test;
SET time_zone = '+00:00';
START TRANSACTION;

INSERT INTO obra (codigo, titulo, ano_publicacao)
SELECT 900001, 'Obra de demonstracao', 2026
WHERE NOT EXISTS (SELECT 1 FROM obra WHERE codigo = 900001);

INSERT INTO exemplar (numero_tombo, disponivel, obra_id)
SELECT 'DEMO-900001', TRUE, o.id
FROM obra o
WHERE o.codigo = 900001
AND NOT EXISTS (SELECT 1 FROM exemplar e WHERE e.numero_tombo = 'DEMO-900001');

INSERT INTO autor (nome)
SELECT 'Autor de demonstracao'
WHERE NOT EXISTS (SELECT 1 FROM autor WHERE nome = 'Autor de demonstracao');

INSERT INTO autor_obra (autor_id, obra_id)
SELECT a.id, o.id
FROM autor a JOIN obra o ON o.codigo = 900001
WHERE a.nome = 'Autor de demonstracao'
AND NOT EXISTS (SELECT 1 FROM autor_obra ao WHERE ao.autor_id = a.id AND ao.obra_id = o.id);

COMMIT;
