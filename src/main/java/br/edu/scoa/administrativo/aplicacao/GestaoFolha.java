package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class GestaoFolha {
    private final IdentidadeParaAdministrativo identidade;
    private final CadastroPessoalParaFolha cadastroPessoal;
    private final RepositorioFolha repositorio;
    private final RepositorioAdministrativo funcionarios;
    private final Clock relogio;

    public GestaoFolha(IdentidadeParaAdministrativo identidade, CadastroPessoalParaFolha cadastroPessoal,
                       RepositorioFolha repositorio, RepositorioAdministrativo funcionarios, Clock relogio) {
        this.identidade = Objects.requireNonNull(identidade);
        this.cadastroPessoal = Objects.requireNonNull(cadastroPessoal);
        this.repositorio = Objects.requireNonNull(repositorio);
        this.funcionarios = Objects.requireNonNull(funcionarios);
        this.relogio = Objects.requireNonNull(relogio);
    }

    public ParametroRemuneratorio definirParametro(Object sessao, long funcionarioId, BigDecimal salarioBase,
                                                    LocalDate desde, LocalDate ate, String origem, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        return repositorio.salvarParametro(new ParametroRemuneratorio(0, funcionarioId, salarioBase, desde, ate,
                origem, autor, relogio.instant(), operacaoId));
    }

    public RubricaRemuneratoria registrarRubrica(Object sessao, long funcionarioId,
            RubricaRemuneratoria.TipoRubrica tipo, String codigo, String descricao, BigDecimal valor,
            LocalDate desde, LocalDate ate, String origem, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        return repositorio.salvarRubrica(new RubricaRemuneratoria(0, funcionarioId, tipo, codigo, descricao,
                valor, desde, ate, origem, autor, relogio.instant(), operacaoId));
    }

    public CalculoFolha calcular(Object sessao, CompetenciaFolha competencia, String origem, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        String origemNormalizada = ParametroRemuneratorio.texto(origem, "Origem");
        String operacaoNormalizada = ParametroRemuneratorio.operacao(operacaoId);
        var anterior = repositorio.consultarCalculoPorOperacao(operacaoNormalizada);
        if (anterior.isPresent()) {
            CalculoFolha salvo = anterior.get();
            if (!salvo.competencia().equals(competencia) || salvo.autorId() != autor
                    || !salvo.origem().equals(origemNormalizada)) {
                throw new IllegalStateException("Operação de folha reutilizada com dados diferentes.");
            }
            return salvo;
        }
        if (repositorio.competenciaValidada(competencia)) throw new IllegalStateException("Competência já validada; recálculo bloqueado.");

        var completude = new HashMap<Long, Boolean>();
        for (Funcionario funcionario : funcionarios.listarFuncionarios()) {
            completude.computeIfAbsent(funcionario.pessoaId(),
                    pessoaId -> cadastroPessoal.pessoaTemCadastroCompleto(sessao, pessoaId));
        }
        return repositorio.calcular(competencia, autor, relogio.instant(), origemNormalizada,
                operacaoNormalizada, Map.copyOf(completude));
    }

    public ValidacaoFolha validar(Object sessao, CompetenciaFolha competencia, String origem, String operacaoId) {
        long validador = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        return repositorio.validar(Objects.requireNonNull(competencia), validador, relogio.instant(),
                ParametroRemuneratorio.texto(origem, "Origem"), ParametroRemuneratorio.operacao(operacaoId));
    }

    public ConsolidadoFolha emitirConsolidado(Object sessao, CompetenciaFolha competencia,
                                               String origem, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        return repositorio.emitirConsolidado(Objects.requireNonNull(competencia), autor, relogio.instant(),
                ParametroRemuneratorio.texto(origem, "Origem"), ParametroRemuneratorio.operacao(operacaoId));
    }

    public DemonstrativoFolha emitirDemonstrativo(Object sessao, CompetenciaFolha competencia,
                                                   long funcionarioId, String origem, String operacaoId) {
        SessaoAdministrativa conta = identidade.exigirContaAtiva(sessao);
        boolean coordenador = false;
        SessaoAdministrativa sessaoCoordenador = null;
        try {
            sessaoCoordenador = identidade.exigirCoordenadorAtivo(sessao);
            coordenador = true;
        } catch (RuntimeException falhaAoVerificarPerfil) {
            // A conta foi validada antes da consulta; confirme que continua ativa antes de permitir apenas o próprio registro.
            SessaoAdministrativa confirmada = identidade.exigirContaAtiva(sessao);
            if (confirmada.usuarioId() != conta.usuarioId() || confirmada.pessoaId() != conta.pessoaId())
                throw new SecurityException("Sessão institucional inconsistente.", falhaAoVerificarPerfil);
        }
        if (coordenador && (sessaoCoordenador.usuarioId() != conta.usuarioId() || sessaoCoordenador.pessoaId() != conta.pessoaId()))
            throw new SecurityException("Sessão institucional inconsistente.");

        CompetenciaFolha comp = Objects.requireNonNull(competencia);
        Optional<ResultadoFolhaFuncionario> resultado = repositorio.consultarResultadoValidado(comp, funcionarioId);
        if (!coordenador && (resultado.isEmpty() || resultado.get().pessoaId() != conta.pessoaId()))
            throw new SecurityException("Acesso ao demonstrativo não autorizado.");
        if (resultado.isEmpty() || !resultado.get().elegivel())
            throw new IllegalArgumentException("Demonstrativo indisponível para este funcionário.");

        return repositorio.emitirDemonstrativo(comp, funcionarioId, conta.usuarioId(), relogio.instant(),
                ParametroRemuneratorio.texto(origem, "Origem"), ParametroRemuneratorio.operacao(operacaoId));
    }
}
