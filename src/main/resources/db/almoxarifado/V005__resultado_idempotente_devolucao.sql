ALTER TABLE devolucao_material
    ADD COLUMN quantidade_devolvida_resultante INT NOT NULL DEFAULT 0;

UPDATE devolucao_material d
JOIN (
    SELECT id,
           SUM(quantidade) OVER (
               PARTITION BY retirada_id
               ORDER BY id
               ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
           ) AS quantidade_resultante
    FROM devolucao_material
) historico ON historico.id = d.id
SET d.quantidade_devolvida_resultante = historico.quantidade_resultante;

ALTER TABLE devolucao_material
    ADD CONSTRAINT ck_devolucao_resultante
        CHECK (quantidade_devolvida_resultante >= quantidade);
