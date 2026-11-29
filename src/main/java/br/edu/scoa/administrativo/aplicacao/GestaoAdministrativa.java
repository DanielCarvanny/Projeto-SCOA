package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.*;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class GestaoAdministrativa {
    private final IdentidadeParaAdministrativo identidade;
    private final RepositorioAdministrativo repositorio;

    public GestaoAdministrativa(IdentidadeParaAdministrativo identidade, RepositorioAdministrativo repositorio) {
        this.identidade = Objects.requireNonNull(identidade);
        this.repositorio = Objects.requireNonNull(repositorio);
    }

    public Setor cadastrarSetor(Object sessao, String codigo, String nome, String descricao) {
        exigirCoordenador(sessao);
        return repositorio.salvar(Setor.novo(codigo, nome, descricao));
    }

    public List<Setor> listarSetores(Object sessao) {
        exigirCoordenador(sessao);
        return repositorio.listarSetores();
    }

    public Optional<Setor> consultarSetor(Object sessao, long id) {
        exigirCoordenador(sessao);
        return repositorio.consultarSetor(id);
    }

    public Setor alterarAtivoSetor(Object sessao, long id, boolean estaAtivo) {
        exigirCoordenador(sessao);
        return repositorio.alterarAtivoSetor(id, estaAtivo);
    }

    public CentroCusto cadastrarCentroCusto(Object sessao, String codigo, String nome, long setorId) {
        exigirCoordenador(sessao);
        if (repositorio.consultarSetor(setorId).isEmpty()) throw new IllegalArgumentException("Setor não encontrado.");
        return repositorio.salvar(CentroCusto.novo(codigo, nome, setorId));
    }

    public List<CentroCusto> listarCentrosCusto(Object sessao) {
        exigirCoordenador(sessao);
        return repositorio.listarCentrosCusto();
    }

    public Optional<CentroCusto> consultarCentroCusto(Object sessao, long id) {
        exigirCoordenador(sessao);
        return repositorio.consultarCentroCusto(id);
    }

    public CentroCusto alterarAtivoCentroCusto(Object sessao, long id, boolean estaAtivo) {
        exigirCoordenador(sessao);
        return repositorio.alterarAtivoCentroCusto(id, estaAtivo);
    }

    public Funcionario cadastrarFuncionario(Object sessao, long pessoaId, long centroCustoId) {
        return cadastrarFuncionario(sessao, pessoaId, centroCustoId, TipoVinculoFuncionario.EFETIVO);
    }

    public Funcionario cadastrarFuncionario(Object sessao, long pessoaId, long centroCustoId,
                                             TipoVinculoFuncionario tipoVinculo) {
        exigirCoordenador(sessao);
        if (!identidade.pessoaExiste(sessao, pessoaId)) throw new IllegalArgumentException("Pessoa institucional não encontrada.");
        if (repositorio.consultarCentroCusto(centroCustoId).isEmpty()) throw new IllegalArgumentException("Centro de custo não encontrado.");
        return repositorio.salvar(Funcionario.novo(pessoaId, centroCustoId, tipoVinculo));
    }

    public List<Funcionario> listarFuncionarios(Object sessao) {
        exigirCoordenador(sessao);
        return repositorio.listarFuncionarios();
    }

    public Optional<Funcionario> consultarFuncionario(Object sessao, long id) {
        exigirCoordenador(sessao);
        return repositorio.consultarFuncionario(id);
    }

    public Funcionario alterarAtivoFuncionario(Object sessao, long id, boolean estaAtivo) {
        exigirCoordenador(sessao);
        return repositorio.alterarAtivoFuncionario(id, estaAtivo);
    }

    public Funcionario consultarVinculoProprio(Object sessao, long funcionarioId) {
        SessaoAdministrativa identidadeAtiva = identidade.exigirContaAtiva(sessao);
        Funcionario funcionario = repositorio.consultarFuncionario(funcionarioId)
                .orElseThrow(() -> new IllegalArgumentException("Vínculo funcional não encontrado."));
        if (funcionario.pessoaId() != identidadeAtiva.pessoaId()) {
            throw new SecurityException("Acesso negado ao vínculo funcional de outra pessoa.");
        }
        return funcionario;
    }

    public Recurso cadastrarRecurso(Object sessao, String codigo, String nome, String categoria) {
        exigirCoordenador(sessao);
        return repositorio.salvar(Recurso.novo(codigo, nome, categoria));
    }

    public List<Recurso> listarRecursos(Object sessao) {
        exigirCoordenador(sessao);
        return repositorio.listarRecursos();
    }

    public Optional<Recurso> consultarRecurso(Object sessao, long id) {
        exigirCoordenador(sessao);
        return repositorio.consultarRecurso(id);
    }

    public Recurso alterarAtivoRecurso(Object sessao, long id, boolean estaAtivo) {
        exigirCoordenador(sessao);
        return repositorio.alterarAtivoRecurso(id, estaAtivo);
    }

    private SessaoAdministrativa exigirCoordenador(Object sessao) {
        return identidade.exigirCoordenadorAtivo(sessao);
    }
}
