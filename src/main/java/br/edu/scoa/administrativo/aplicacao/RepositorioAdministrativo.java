package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.*;
import java.util.List;
import java.util.Optional;

public interface RepositorioAdministrativo {
    Setor salvar(Setor setor);
    Setor alterarAtivoSetor(long id, boolean estaAtivo);
    Optional<Setor> consultarSetor(long id);
    List<Setor> listarSetores();
    CentroCusto salvar(CentroCusto centroCusto);
    CentroCusto alterarAtivoCentroCusto(long id, boolean estaAtivo);
    Optional<CentroCusto> consultarCentroCusto(long id);
    List<CentroCusto> listarCentrosCusto();
    Funcionario salvar(Funcionario funcionario);
    Funcionario alterarAtivoFuncionario(long id, boolean estaAtivo);
    Optional<Funcionario> consultarFuncionario(long id);
    Optional<Funcionario> consultarFuncionarioPorPessoa(long pessoaId);
    List<Funcionario> listarFuncionarios();
    Recurso salvar(Recurso recurso);
    Recurso alterarAtivoRecurso(long id, boolean estaAtivo);
    Optional<Recurso> consultarRecurso(long id);
    List<Recurso> listarRecursos();
}
