package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class GestaoAdministrativaTest {
    @Test void coordenadorCadastraSetorCentroFuncionarioERecurso() {
        var repositorio = new RepositorioFalso();
        var gestao = new GestaoAdministrativa(new IdentidadeFalsa(true, 50, 700), repositorio);
        Setor setor = gestao.cadastrarSetor(new Object(), "ADM", "Administração", "Prédio central");
        CentroCusto centro = gestao.cadastrarCentroCusto(new Object(), "CC-10", "Operações", setor.id());
        Funcionario funcionario = gestao.cadastrarFuncionario(new Object(), 700, centro.id());
        Recurso recurso = gestao.cadastrarRecurso(new Object(), "NOTE-1", "Notebook", "TI");

        assertEquals(700, funcionario.pessoaId());
        assertEquals("TI", recurso.categoria());
    }

    @Test void recusaGerenciamentoSemCoordenadorAtivo() {
        var gestao = new GestaoAdministrativa(new IdentidadeFalsa(false, 0, 700), new RepositorioFalso());
        assertThrows(SecurityException.class, () -> gestao.cadastrarSetor(new Object(), "ADM", "Administração", ""));
    }

    @Test void contaAtivaConsultaSomenteVinculoDaPessoaDaSessao() {
        var repositorio = new RepositorioFalso();
        repositorio.funcionarios.put(3L, new Funcionario(3, 700, 11, true));
        repositorio.funcionarios.put(4L, new Funcionario(4, 701, 11, true));
        var gestao = new GestaoAdministrativa(new IdentidadeFalsa(true, 50, 700), repositorio);

        assertEquals(700, gestao.consultarVinculoProprio(new Object(), 3).pessoaId());
        assertThrows(SecurityException.class, () -> gestao.consultarVinculoProprio(new Object(), 4));
        assertEquals(2, repositorio.consultasFuncionario);
    }

    @Test void identidadeDeveRejeitarSessaoInativaAntesDaConsulta() {
        var repositorio = new RepositorioFalso();
        var identidade = new IdentidadeFalsa(true, 50, 700) {
            @Override public SessaoAdministrativa exigirContaAtiva(Object sessao) {
                throw new SecurityException("Sessão inválida ou conta inativa.");
            }
        };
        var gestao = new GestaoAdministrativa(identidade, repositorio);
        assertThrows(SecurityException.class, () -> gestao.consultarVinculoProprio(new Object(), 3));
        assertEquals(0, repositorio.consultasFuncionario);
    }

    @Test void validaCamposEReferenciasObrigatorias() {
        assertThrows(IllegalArgumentException.class, () -> Setor.novo(" ", "Administração", ""));
        assertThrows(IllegalArgumentException.class, () -> CentroCusto.novo("CC", "Operações", 0));
        assertThrows(IllegalArgumentException.class, () -> Recurso.novo("R", "", "TI"));
        assertThrows(IllegalArgumentException.class, () -> Funcionario.novo(700, 0));
    }

    @Test void mensagensDeValidacaoIdentificamAEntidadeCorreta() {
        var setor = assertThrows(IllegalArgumentException.class, () -> Setor.novo("", "Administração", ""));
        var centro = assertThrows(IllegalArgumentException.class, () -> CentroCusto.novo("", "Operações", 1));
        var recurso = assertThrows(IllegalArgumentException.class, () -> Recurso.novo("R", "Projetor", ""));

        assertEquals("Setor: valor inválido para código.", setor.getMessage());
        assertEquals("Centro de custo: valor inválido para código.", centro.getMessage());
        assertEquals("Recurso: valor inválido para categoria.", recurso.getMessage());
    }

    private static class IdentidadeFalsa implements IdentidadeParaAdministrativo {
        private final boolean coordenador;
        private final long usuarioId;
        private final long pessoaId;
        IdentidadeFalsa(boolean coordenador, long usuarioId, long pessoaId) {
            this.coordenador = coordenador; this.usuarioId = usuarioId; this.pessoaId = pessoaId;
        }
        public SessaoAdministrativa exigirContaAtiva(Object sessao) { return new SessaoAdministrativa(usuarioId, pessoaId); }
        public SessaoAdministrativa exigirCoordenadorAtivo(Object sessao) {
            if (!coordenador) throw new SecurityException("Acesso restrito a coordenador ativo.");
            return new SessaoAdministrativa(usuarioId, pessoaId);
        }
        public boolean pessoaExiste(Object sessao, long id) { return id == pessoaId || id == 701; }
    }

    private static final class RepositorioFalso implements RepositorioAdministrativo {
        private long proximoId = 10;
        private int consultasFuncionario;
        private final Map<Long, Setor> setores = new LinkedHashMap<>();
        private final Map<Long, CentroCusto> centros = new LinkedHashMap<>();
        private final Map<Long, Funcionario> funcionarios = new LinkedHashMap<>();
        private final Map<Long, Recurso> recursos = new LinkedHashMap<>();
        private Setor setorNovo(Setor s) { var salvo = new Setor(proximoId++, s.codigo(), s.nome(), s.descricao(), s.estaAtivo()); setores.put(salvo.id(), salvo); return salvo; }
        public Setor salvar(Setor s) { return setorNovo(s); }
        public Setor alterarAtivoSetor(long id, boolean ativo) { var atual = setores.get(id); var novo = new Setor(id, atual.codigo(), atual.nome(), atual.descricao(), ativo); setores.put(id, novo); return novo; }
        public Optional<Setor> consultarSetor(long id) { return Optional.ofNullable(setores.get(id)); }
        public List<Setor> listarSetores() { return List.copyOf(setores.values()); }
        public CentroCusto salvar(CentroCusto c) { var salvo = new CentroCusto(proximoId++, c.codigo(), c.nome(), c.setorId(), c.estaAtivo()); centros.put(salvo.id(), salvo); return salvo; }
        public CentroCusto alterarAtivoCentroCusto(long id, boolean ativo) { var atual = centros.get(id); var novo = new CentroCusto(id, atual.codigo(), atual.nome(), atual.setorId(), ativo); centros.put(id, novo); return novo; }
        public Optional<CentroCusto> consultarCentroCusto(long id) { return Optional.ofNullable(centros.get(id)); }
        public List<CentroCusto> listarCentrosCusto() { return List.copyOf(centros.values()); }
        public Funcionario salvar(Funcionario f) { var salvo = new Funcionario(proximoId++, f.pessoaId(), f.centroCustoId(), f.estaAtivo()); funcionarios.put(salvo.id(), salvo); return salvo; }
        public Funcionario alterarAtivoFuncionario(long id, boolean ativo) { var atual = funcionarios.get(id); var novo = new Funcionario(id, atual.pessoaId(), atual.centroCustoId(), ativo); funcionarios.put(id, novo); return novo; }
        public Optional<Funcionario> consultarFuncionario(long id) { consultasFuncionario++; return Optional.ofNullable(funcionarios.get(id)); }
        public Optional<Funcionario> consultarFuncionarioPorPessoa(long id) { return funcionarios.values().stream().filter(f -> f.pessoaId() == id).findFirst(); }
        public List<Funcionario> listarFuncionarios() { return List.copyOf(funcionarios.values()); }
        public Recurso salvar(Recurso r) { var salvo = new Recurso(proximoId++, r.codigo(), r.nome(), r.categoria(), r.estaAtivo()); recursos.put(salvo.id(), salvo); return salvo; }
        public Recurso alterarAtivoRecurso(long id, boolean ativo) { var atual = recursos.get(id); var novo = new Recurso(id, atual.codigo(), atual.nome(), atual.categoria(), ativo); recursos.put(id, novo); return novo; }
        public Optional<Recurso> consultarRecurso(long id) { return Optional.ofNullable(recursos.get(id)); }
        public List<Recurso> listarRecursos() { return List.copyOf(recursos.values()); }
    }
}
