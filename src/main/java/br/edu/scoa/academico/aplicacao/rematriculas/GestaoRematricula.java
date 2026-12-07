package br.edu.scoa.academico.aplicacao.rematriculas;

import br.edu.scoa.academico.aplicacao.alunos.RepositorioGestaoAlunos;
import br.edu.scoa.academico.aplicacao.curriculo.RepositorioPeriodos;
import br.edu.scoa.academico.aplicacao.identidade.ServicoIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.aplicacao.matriculas.RepositorioMatriculas;
import br.edu.scoa.academico.dominio.alunos.SituacaoCadastral;
import br.edu.scoa.academico.dominio.matriculas.SituacaoMatricula;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

public final class GestaoRematricula {
    public record Confirmacao(long matriculaId, long periodoId, UUID operacao, long autorId, Instant instante) {}

    public interface Repositorio {
        Optional<Confirmacao> consultar(long matriculaId, long periodoId);
        Optional<Confirmacao> porOperacao(UUID operacao);
        Confirmacao registrar(Confirmacao confirmacao);
    }

    public enum Codigo {
        NAO_AUTORIZADO, ENTRADA_INVALIDA, MATRICULA_INAPTA, JANELA_FECHADA,
        IMPEDIMENTO_ATIVO, INTEGRACAO_INDISPONIVEL, OPERACAO_REUTILIZADA
    }

    public static final class Falha extends RuntimeException {
        private final Codigo codigo;

        public Falha(Codigo codigo) {
            super(codigo.name());
            this.codigo = codigo;
        }

        public Codigo codigo() { return codigo; }
    }

    private final ServicoIdentidade identidade;
    private final RepositorioMatriculas matriculas;
    private final RepositorioGestaoAlunos alunos;
    private final RepositorioPeriodos periodos;
    private final AvaliarImpedimentosRematricula impedimentos;
    private final Repositorio repositorio;
    private final Clock relogio;

    public GestaoRematricula(ServicoIdentidade identidade, RepositorioMatriculas matriculas,
            RepositorioGestaoAlunos alunos, RepositorioPeriodos periodos,
            AvaliarImpedimentosRematricula impedimentos, Repositorio repositorio, Clock relogio) {
        this.identidade = identidade;
        this.matriculas = matriculas;
        this.alunos = alunos;
        this.periodos = periodos;
        this.impedimentos = impedimentos;
        this.repositorio = repositorio;
        this.relogio = relogio;
    }

    public AvaliarImpedimentosRematricula.Resultado consultarImpedimentos(Sessao sessao, long matriculaId) {
        autorizar(sessao);
        return impedimentos.avaliar(pessoaDaMatricula(matriculaId));
    }

    public Confirmacao confirmar(Sessao sessao, long matriculaId, long periodoId, UUID operacao) {
        autorizar(sessao);
        if (matriculaId <= 0 || periodoId <= 0 || operacao == null) throw new Falha(Codigo.ENTRADA_INVALIDA);
        var repeticao = repositorio.porOperacao(operacao);
        if (repeticao.isPresent()) return verificarRepeticao(repeticao.get(), matriculaId, periodoId);
        var existente = repositorio.consultar(matriculaId, periodoId);
        if (existente.isPresent()) return existente.get();

        long pessoaId = pessoaDaMatricula(matriculaId);
        if (!periodos.consultar(periodoId).matriculaEstaAberta(relogio.instant())) {
            throw new Falha(Codigo.JANELA_FECHADA);
        }
        var resultado = impedimentos.avaliar(pessoaId);
        if (!resultado.financeiro().disponivel() || !resultado.biblioteca().disponivel()) {
            throw new Falha(Codigo.INTEGRACAO_INDISPONIVEL);
        }
        if (!resultado.permiteRematricula()) throw new Falha(Codigo.IMPEDIMENTO_ATIVO);
        var instante = relogio.instant().truncatedTo(ChronoUnit.MICROS);
        if (!periodos.consultar(periodoId).matriculaEstaAberta(instante)) throw new Falha(Codigo.JANELA_FECHADA);
        return repositorio.registrar(new Confirmacao(matriculaId, periodoId, operacao, sessao.usuarioId(), instante));
    }

    public static Confirmacao verificarRepeticao(Confirmacao confirmacao, long matriculaId, long periodoId) {
        if (confirmacao.matriculaId() != matriculaId || confirmacao.periodoId() != periodoId) {
            throw new Falha(Codigo.OPERACAO_REUTILIZADA);
        }
        return confirmacao;
    }

    private long pessoaDaMatricula(long matriculaId) {
        if (matriculaId <= 0) throw new Falha(Codigo.ENTRADA_INVALIDA);
        var matricula = matriculas.consultar(matriculaId)
                .filter(item -> item.situacao() == SituacaoMatricula.ATIVA)
                .orElseThrow(() -> new Falha(Codigo.MATRICULA_INAPTA));
        return alunos.consultar(matricula.alunoId())
                .filter(aluno -> aluno.situacaoCadastral() == SituacaoCadastral.ATIVO)
                .orElseThrow(() -> new Falha(Codigo.MATRICULA_INAPTA)).pessoaId();
    }

    private void autorizar(Sessao sessao) {
        if (sessao == null || !identidade.coordenador(sessao)) throw new Falha(Codigo.NAO_AUTORIZADO);
    }
}