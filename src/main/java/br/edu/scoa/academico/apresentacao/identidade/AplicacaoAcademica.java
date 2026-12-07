package br.edu.scoa.academico.apresentacao.identidade;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import br.edu.scoa.academico.aplicacao.identidade.*;
import br.edu.scoa.academico.aplicacao.alunos.*;
import br.edu.scoa.academico.aplicacao.professores.*;
import br.edu.scoa.academico.apresentacao.alunos.*;
import br.edu.scoa.academico.apresentacao.professores.*;
import br.edu.scoa.academico.infraestrutura.identidade.*;
import br.edu.scoa.academico.infraestrutura.persistencia.*;
import br.edu.scoa.academico.apresentacao.AdaptadorIdentidadeParaAdministrativo;
import br.edu.scoa.administrativo.aplicacao.GestaoFolha;
import br.edu.scoa.administrativo.aplicacao.GestaoAdministrativa;
import br.edu.scoa.administrativo.aplicacao.GestaoAdministrativa;
import br.edu.scoa.administrativo.infraestrutura.persistencia.RepositorioAdministrativoMysql;
import br.edu.scoa.administrativo.infraestrutura.persistencia.RepositorioFolhaMysql;
import br.edu.scoa.administrativo.infraestrutura.persistencia.MigracoesAdministrativo;
import br.edu.scoa.almoxarifado.infraestrutura.persistencia.MigracoesAlmoxarifado;
import br.edu.scoa.almoxarifado.aplicacao.RelatoriosEstoque;
import br.edu.scoa.almoxarifado.aplicacao.GestaoEstoque;
import br.edu.scoa.almoxarifado.aplicacao.IdentidadeParaMovimentacao;
import br.edu.scoa.almoxarifado.aplicacao.GestaoRetiradas;
import br.edu.scoa.almoxarifado.aplicacao.CatalogoAdministrativoParaPatrimonio;
import br.edu.scoa.almoxarifado.infraestrutura.persistencia.RepositorioAlmoxarifadoMysql;
import br.edu.scoa.almoxarifado.infraestrutura.persistencia.RepositorioRelatoriosEstoqueMysql;
import br.edu.scoa.almoxarifado.apresentacao.PainelConsultaEstoque;
import br.edu.scoa.administrativo.apresentacao.PainelConsultaAdministrativa;
import java.time.Clock;
import java.util.Arrays;
import javax.swing.*;

public final class AplicacaoAcademica {
    private AplicacaoAcademica(){}
    public static void main(String[] argumentos){
        try{
            var banco=ConfiguracaoBanco.doAmbiente(System.getenv(),"SCOA_DB_");
            if(argumentos.length==1&&argumentos[0].equals("--migrar")){
                MigracoesIdentidade.executar(banco);
                var f=MigracoesAcademico.configurar(banco);
                // Identidade foi instalada primeiro: baseline explícita só para o histórico acadêmico novo.
                if(f.info().applied().length==0)MigracoesAplicacao.inicializarHistoricoAcademico(banco);
                f.migrate();
                MigracoesAlmoxarifado.configurar(banco).migrate();
                MigracoesAdministrativo.configurar(banco).migrate();
                System.out.println("Migrações concluídas.");return;
            }
            var senhas=new SenhasPbkdf2();var repo=new RepositorioIdentidadeMysql(banco,senhas);
            if(argumentos.length==1&&argumentos[0].equals("--redefinir-senha")){
                var console=System.console();
                if(console==null)throw new IllegalStateException("Execute em um terminal interativo para informar a nova senha sem exibi-la.");
                String login=ServicoIdentidade.login(console.readLine("Login do coordenador ativo: "));
                if(!"REDEFINIR".equals(console.readLine("Digite REDEFINIR para confirmar a troca local da senha: ")))
                    throw new IllegalStateException("Redefinição cancelada.");
                char[] primeira=console.readPassword("Nova senha (mínimo 8 caracteres): ");
                char[] segunda=console.readPassword("Repita a nova senha: ");
                try{
                    if(!Arrays.equals(primeira,segunda))throw new FalhaIdentidade(FalhaIdentidade.Codigo.SENHA_INVALIDA);
                    repo.redefinirSenhaCoordenadorAtivo(login,senhas.gerar(primeira));
                    System.out.println("Senha redefinida. Sessões anteriores foram invalidadas; entre novamente.");
                }finally{if(primeira!=null)Arrays.fill(primeira,'\0');if(segunda!=null)Arrays.fill(segunda,'\0');}
                return;
            }
            if(argumentos.length==1&&argumentos[0].equals("--inicializar")){
                var console=System.console();if(console==null)throw new IllegalStateException("Execute em um terminal interativo para informar a senha sem exibi-la.");
                String cpf=ValidacaoPessoa.cpf(console.readLine("CPF do primeiro coordenador: "));
                String nome=console.readLine("Nome: "),email=console.readLine("E-mail: "),login=ServicoIdentidade.login(console.readLine("Login: "));
                ValidacaoPessoa.dados(nome,email,"");char[] senha=console.readPassword("Senha inicial (mínimo 8 caracteres): ");
                try{repo.inicializar(cpf,nome.trim(),email.trim(),login,senhas.gerar(senha));System.out.println("Conta inicial criada. Abra a aplicação e entre com suas credenciais.");}finally{if(senha!=null)Arrays.fill(senha,'\0');}return;
            }
            if(argumentos.length!=0&&!argumentos[0].equals("--semear-demonstracao"))throw new IllegalArgumentException("Use --migrar, --inicializar, --redefinir-senha, --semear-demonstracao ou nenhum argumento para abrir.");
            var identidade=new ServicoIdentidade(repo,senhas,Clock.systemUTC());
            if(argumentos.length==1&&argumentos[0].equals("--semear-demonstracao")){
                var console=System.console();
                if(console==null)throw new IllegalStateException("Execute em um terminal interativo para autenticar o coordenador sem exibir a senha.");
                String login=ServicoIdentidade.login(console.readLine("Login do coordenador: "));
                char[] senha=console.readPassword("Senha do coordenador: ");
                Sessao sessao;
                try{sessao=identidade.entrar(login,senha);}finally{if(senha!=null)Arrays.fill(senha,'\0');}
                try{
                    var identidadeAdministrativa=new AdaptadorIdentidadeParaAdministrativo(identidade);
                    var repositorioAdministrativo=new RepositorioAdministrativoMysql(banco);
                    var administracao=new GestaoAdministrativa(identidadeAdministrativa,repositorioAdministrativo);
                    var setor=administracao.listarSetores(sessao).stream().filter(s->s.codigo().equals("DEMO-SETOR-01"))
                            .findFirst().orElseGet(()->administracao.cadastrarSetor(sessao,"DEMO-SETOR-01","Setor de Demonstração","Registro sintético para demonstração local."));
                    var centro=administracao.listarCentrosCusto(sessao).stream().filter(c->c.codigo().equals("DEMO-CENTRO-01"))
                            .findFirst().orElseGet(()->administracao.cadastrarCentroCusto(sessao,"DEMO-CENTRO-01","Centro de Demonstração",setor.id()));
                    if(administracao.listarRecursos(sessao).stream().noneMatch(r->r.codigo().equals("DEMO-RECURSO-01")))
                        administracao.cadastrarRecurso(sessao,"DEMO-RECURSO-01","Recurso de Demonstração","MATERIAL");
                    if(administracao.listarFuncionarios(sessao).stream().noneMatch(f->f.pessoaId()==sessao.pessoaId()))
                        administracao.cadastrarFuncionario(sessao,sessao.pessoaId(),centro.id());

                    var almoxarifado=new br.edu.scoa.almoxarifado.aplicacao.GestaoAlmoxarifado(
                            new br.edu.scoa.almoxarifado.infraestrutura.persistencia.RepositorioAlmoxarifadoMysql(banco));
                    var local=almoxarifado.consultarLocalizacoes().stream().filter(l->l.nome().equals("DEMO-LOCAL-01"))
                            .findFirst().orElseGet(()->almoxarifado.cadastrarLocalizacao("DEMO-LOCAL-01","Localização sintética de demonstração."));
                    var produto=almoxarifado.consultarProdutos().stream().filter(p->p.nome().equals("Produto de Demonstração"))
                            .findFirst().orElseGet(()->almoxarifado.cadastrarProduto("Produto de Demonstração",
                                    br.edu.scoa.almoxarifado.dominio.TipoProduto.MATERIAL_CONSUMO,"UN","DEMO0001",local.id(),2,20));
                    if(produto.id()>0){
                        var estoque=new br.edu.scoa.almoxarifado.aplicacao.GestaoEstoque(sessaoInstitucional->{
                            if(!(sessaoInstitucional instanceof Sessao autenticada))throw new FalhaIdentidade(FalhaIdentidade.Codigo.SESSAO_INVALIDA);
                            var conta=identidade.verificar(autenticada);
                            if(conta.perfil()!=br.edu.scoa.academico.dominio.identidade.Perfil.COORDENADOR)throw new FalhaIdentidade(FalhaIdentidade.Codigo.NAO_AUTORIZADO);
                            return conta.id();
                        },new br.edu.scoa.almoxarifado.infraestrutura.persistencia.RepositorioMovimentacoesEstoqueMysql(banco),Clock.systemUTC());
                        estoque.entrada(sessao,produto.id(),10,"DEMONSTRACAO_LOCAL","DEMO-ESTOQUE-ENTRADA-01");
                    }
                    System.out.println("Dados sintéticos de demonstração prontos. Reabra Almoxarifado e Administrativo para consultar.");
                }finally{identidade.sair(sessao);}
                return;
            }
            var identidadeAdministrativa=new AdaptadorIdentidadeParaAdministrativo(identidade);
            // ADM-03A fica composto e pronto para uso, sem acrescentar fluxo/tela de emissão da folha.
            GestaoFolha gestaoFolha=new GestaoFolha(identidadeAdministrativa,identidadeAdministrativa,
                    new RepositorioFolhaMysql(banco),new RepositorioAdministrativoMysql(banco),Clock.systemUTC());
            var repositorioAdministrativo=new RepositorioAdministrativoMysql(banco);
            var gestaoAdministrativa=new GestaoAdministrativa(identidadeAdministrativa,repositorioAdministrativo);
            var gestaoAlmoxarifado=new br.edu.scoa.almoxarifado.aplicacao.GestaoAlmoxarifado(
                    new RepositorioAlmoxarifadoMysql(banco));
            IdentidadeParaMovimentacao identidadeEstoque=sessaoInstitucional->{
                if(!(sessaoInstitucional instanceof Sessao sessaoValida))
                    throw new FalhaIdentidade(FalhaIdentidade.Codigo.SESSAO_INVALIDA);
                var contaAtiva=identidade.verificar(sessaoValida);
                if(contaAtiva.perfil()!=br.edu.scoa.academico.dominio.identidade.Perfil.COORDENADOR)
                    throw new FalhaIdentidade(FalhaIdentidade.Codigo.NAO_AUTORIZADO);
                return contaAtiva.id();
            };
            var gestaoEstoque=new GestaoEstoque(identidadeEstoque,
                    new br.edu.scoa.almoxarifado.infraestrutura.persistencia.RepositorioMovimentacoesEstoqueMysql(banco),Clock.systemUTC());
            var relatoriosEstoque=new RelatoriosEstoque(identidadeEstoque,new CatalogoAdministrativoParaPatrimonio(repositorioAdministrativo),
                    new RepositorioRelatoriosEstoqueMysql(banco));
            java.util.function.Function<Sessao,GestaoRetiradas> retiradasPorSessao=sessao -> new GestaoRetiradas(
                    identidadeEstoque, pessoaId -> identidade.consultarPessoa(sessao,pessoaId).isPresent(),
                    new br.edu.scoa.almoxarifado.infraestrutura.persistencia.RepositorioRetiradasMysql(banco),Clock.systemUTC());
            var alunos=new RepositorioAlunosMysql(banco);var professores=new RepositorioProfessoresMysql(banco);
            SwingUtilities.invokeLater(()->{
                var dialogos=new DialogosJOptionPane();
                var painel=new PainelIdentidade(identidade,dialogos,(sessao,aluno)->{
                    var acesso=new AcessoAcademicoAutenticado(identidade,sessao,alunos,professores);long autor=sessao.usuarioId();
                    if(!aluno)return new FluxoProfessores(new GestaoProfessores(autor,acesso,acesso,acesso,professores),dialogos,"SCOA · MySQL · operador autenticado");
                    var cadastrar=new CadastrarAluno(acesso,alunos);var consultar=new ConsultarAluno(acesso,alunos);
                    return new FluxoAlunos(new CadastroAlunoPorCpf(autor,acesso,acesso,cadastrar),new ControladorAlunos(autor,cadastrar,consultar,new AtualizarAluno(acesso,alunos)),dialogos,"SCOA · MySQL · operador autenticado",new GestaoFichaAluno(autor,consultar,acesso,acesso));
                },(sessao,tipo)->new br.edu.scoa.academico.apresentacao.curriculo.FluxoCatalogo(new br.edu.scoa.academico.aplicacao.curriculo.GestaoCatalogo(identidade,sessao,new RepositorioCatalogoMysql(banco),Clock.systemUTC()),tipo,dialogos),sessao->new br.edu.scoa.academico.apresentacao.curriculo.FluxoMatrizes(new br.edu.scoa.academico.aplicacao.curriculo.GestaoMatrizes(identidade,sessao,new RepositorioMatrizesMysql(banco),new RepositorioCatalogoMysql(banco),Clock.systemUTC()),dialogos),sessao->new br.edu.scoa.academico.apresentacao.curriculo.FluxoPeriodos(new br.edu.scoa.academico.aplicacao.curriculo.GestaoPeriodos(identidade,sessao,new RepositorioPeriodosMysql(banco),Clock.systemUTC()),dialogos),sessao->new br.edu.scoa.academico.apresentacao.turmas.FluxoTurmas(new br.edu.scoa.academico.aplicacao.turmas.GestaoTurmas(identidade,sessao,new RepositorioTurmasMysql(banco),new RepositorioPeriodosMysql(banco),new RepositorioCatalogoMysql(banco),professores,Clock.systemUTC()),dialogos),null, sessao->br.edu.scoa.academico.apresentacao.avaliacoes.ModuloAvaliacoesMysql.abrir(banco,identidade,sessao,alunos,professores,dialogos), sessao->br.edu.scoa.academico.apresentacao.diarios.ModuloAuditoriaDiarioMysql.abrir(banco,identidade,sessao,alunos,professores,dialogos), sessao->br.edu.scoa.academico.apresentacao.boletins.ModuloBoletimMysql.abrir(banco,identidade,sessao,alunos,professores,dialogos));
                painel.configurarModulosExternos(sessao->new PainelConsultaEstoque(gestaoAlmoxarifado,gestaoEstoque,retiradasPorSessao.apply(sessao),identidade,relatoriosEstoque,sessao),sessao->new PainelConsultaAdministrativa(gestaoAdministrativa,sessao));
                var janela=new JFrame("SCOA — Acadêmico persistente");janela.setContentPane(painel);janela.setSize(860,780);janela.setMinimumSize(new java.awt.Dimension(800,720));janela.setLocationRelativeTo(null);janela.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                janela.addWindowListener(new java.awt.event.WindowAdapter(){public void windowClosing(java.awt.event.WindowEvent e){painel.encerrar();}});janela.setVisible(true);
            });
        }catch(Exception e){System.err.println(e instanceof FalhaIdentidade f?MensagensIdentidade.erro(f):"Não foi possível iniciar. Confira ambiente, banco e migrações. Nenhuma credencial será exibida.");System.exit(1);}
    }
}
