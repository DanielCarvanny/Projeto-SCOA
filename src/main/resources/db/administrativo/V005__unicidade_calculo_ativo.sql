ALTER TABLE calculo_folha
    ADD COLUMN competencia_ativa DATE GENERATED ALWAYS AS
        (CASE WHEN ativo THEN competencia ELSE NULL END) STORED,
    ADD UNIQUE KEY uq_calculo_folha_ativo (competencia_ativa);
