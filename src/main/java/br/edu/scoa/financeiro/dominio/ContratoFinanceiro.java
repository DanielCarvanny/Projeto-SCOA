package br.edu.scoa.financeiro.dominio;

import java.time.LocalDate;

public final class ContratoFinanceiro {
    private final long id;
    private final long pessoaId;
    private final Long alunoId;
    private final LocalDate inicio;
    private final LocalDate fim;
    private final boolean ativo;
    private final ModalidadeCobranca modalidade;

    public ContratoFinanceiro(long id, long pessoaId, Long alunoId, LocalDate inicio, LocalDate fim, boolean ativo, ModalidadeCobranca modalidade) {
        if (pessoaId <= 0 || (alunoId != null && alunoId <= 0) || inicio == null || modalidade == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados do contrato invalidos");
        }
        if (fim != null && fim.isBefore(inicio)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "fim menor que inicio");
        }
        this.id = id;
        this.pessoaId = pessoaId;
        this.alunoId = alunoId;
        this.inicio = inicio;
        this.fim = fim;
        this.ativo = ativo;
        this.modalidade = modalidade;
    }

    public boolean estaVigente(LocalDate d) {
        if (!ativo || d == null || d.isBefore(inicio)) {
            return false;
        }
        return fim == null || !d.isAfter(fim);
    }

    public CoberturaVigenciaContrato coberturaNoPeriodo(LocalDate inicioPeriodo, LocalDate fimPeriodo) {
        if (inicioPeriodo == null || fimPeriodo == null || fimPeriodo.isBefore(inicioPeriodo)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        if (!ativo || inicio.isAfter(fimPeriodo) || (fim != null && fim.isBefore(inicioPeriodo))) {
            return CoberturaVigenciaContrato.FORA_DA_VIGENCIA;
        }
        if (!inicio.isAfter(inicioPeriodo) && (fim == null || !fim.isBefore(fimPeriodo))) {
            return CoberturaVigenciaContrato.INTEGRAL;
        }
        return CoberturaVigenciaContrato.PARCIAL;
    }

    public long id() { return id; }
    public long pessoaId() { return pessoaId; }
    public Long alunoId() { return alunoId; }
    public LocalDate inicio() { return inicio; }
    public LocalDate fim() { return fim; }
    public boolean ativo() { return ativo; }
    public ModalidadeCobranca modalidade() { return modalidade; }
}
