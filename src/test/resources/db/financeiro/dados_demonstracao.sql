USE scoa_test;
SET time_zone = '+00:00';
START TRANSACTION;

INSERT INTO contrato_financeiro (pessoa_id, data_inicio, data_fim, ativo)
SELECT 900001, '2099-01-01', '2099-12-31', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM contrato_financeiro
    WHERE pessoa_id = 900001 AND data_inicio = '2099-01-01' AND data_fim = '2099-12-31'
);

INSERT INTO modalidade_cobranca (contrato_id, tipo, valor, criterio)
SELECT c.id, 'FIXA', 100.00, 'Demonstração de teste'
FROM contrato_financeiro c
WHERE c.pessoa_id = 900001 AND c.data_inicio = '2099-01-01' AND c.data_fim = '2099-12-31'
AND NOT EXISTS (SELECT 1 FROM modalidade_cobranca m WHERE m.contrato_id = c.id);

INSERT INTO financeiro_auditoria (usuario_id, operacao, entidade, entidade_id)
SELECT 7, 'CADASTRO', 'CONTRATO_FINANCEIRO', c.id
FROM contrato_financeiro c
JOIN modalidade_cobranca m ON m.contrato_id = c.id
WHERE c.pessoa_id = 900001 AND c.data_inicio = '2099-01-01' AND c.data_fim = '2099-12-31'
AND m.tipo = 'FIXA' AND m.valor = 100.00 AND m.criterio = 'Demonstração de teste'
AND NOT EXISTS (
    SELECT 1 FROM financeiro_auditoria a
    WHERE a.entidade = 'CONTRATO_FINANCEIRO' AND a.entidade_id = c.id
);

INSERT INTO cobranca (pessoa_id, contrato_id, origem, competencia, data_vencimento,
        valor_bruto, valor_liquido, saldo, situacao)
SELECT c.pessoa_id, c.id, 'MENSALIDADE', '2099-06', '2099-06-20', 100.00, 100.00, 100.00, 'ABERTA'
FROM contrato_financeiro c
JOIN modalidade_cobranca m ON m.contrato_id = c.id
WHERE c.pessoa_id = 900001 AND c.data_inicio = '2099-01-01' AND c.data_fim = '2099-12-31'
AND m.tipo = 'FIXA' AND m.valor = 100.00 AND m.criterio = 'Demonstração de teste'
AND NOT EXISTS (
    SELECT 1 FROM cobranca b
    WHERE b.contrato_id = c.id AND b.competencia = '2099-06' AND b.origem = 'MENSALIDADE'
);

INSERT INTO financeiro_auditoria (usuario_id, operacao, entidade, entidade_id)
SELECT 7, 'CADASTRO', 'COBRANCA', b.id
FROM cobranca b
JOIN contrato_financeiro c ON c.id = b.contrato_id
WHERE c.pessoa_id = 900001 AND c.data_inicio = '2099-01-01' AND c.data_fim = '2099-12-31'
AND b.competencia = '2099-06' AND b.origem = 'MENSALIDADE'
AND NOT EXISTS (
    SELECT 1 FROM financeiro_auditoria a
    WHERE a.entidade = 'COBRANCA' AND a.entidade_id = b.id
);

COMMIT;

SELECT c.id AS contrato_id, c.pessoa_id, c.data_inicio, c.data_fim, m.tipo, m.valor, m.criterio
FROM contrato_financeiro c
JOIN modalidade_cobranca m ON m.contrato_id = c.id
WHERE c.pessoa_id = 900001 AND c.data_inicio = '2099-01-01' AND c.data_fim = '2099-12-31';

SELECT id AS cobranca_id, contrato_id, competencia, data_vencimento, valor_bruto, saldo, situacao
FROM cobranca
WHERE pessoa_id = 900001 AND competencia = '2099-06' AND origem = 'MENSALIDADE';
