package br.edu.scoa.academico.apresentacao.identidade;
import br.edu.scoa.academico.aplicacao.identidade.*;
import br.edu.scoa.academico.aplicacao.alunos.*;
import br.edu.scoa.academico.aplicacao.professores.*;
import br.edu.scoa.academico.apresentacao.alunos.*;
import br.edu.scoa.academico.apresentacao.professores.*;
import br.edu.scoa.academico.dominio.identidade.Perfil;
import br.edu.scoa.academico.infraestrutura.identidade.*;
import br.edu.scoa.academico.infraestrutura.persistencia.*;
import java.time.Clock;
import java.util.Arrays;
import java.util.Map;
import javax.swing.*;
import com.mysql.cj.jdbc.MysqlDataSource;
import br.edu.scoa.financeiro.aplicacao.academico.ConsultaInscricoesAcademicas;
import br.edu.scoa.financeiro.apresentacao.FabricaPainelFinanceiro;
import br.edu.scoa.financeiro.infraestrutura.persistencia.MigracoesFinanceiro;

public final class AplicacaoAcademica {
    private AplicacaoAcademica(){}
    public static void main(String[] argumentos){
        try{
            var ambiente=System.getenv();
            var banco=ConfiguracaoBanco.doAmbiente(ambiente,"SCOA_DB_");
            var fonteFinanceira=fonteFinanceira(ambiente);
            if(argumentos.length==1&&argumentos[0].equals("--migrar")){
                MigracoesIdentidade.executar(banco);
                var f=MigracoesAcademico.configurar(banco);
                // Identidade foi instalada primeiro: baseline explícita só para o histórico acadêmico novo.
                if(f.info().applied().length==0)MigracoesAplicacao.inicializarHistoricoAcademico(banco);
                f.migrate();MigracoesFinanceiro.executar(fonteFinanceira);System.out.println("Migrações concluídas.");return;
            }
            var senhas=new SenhasPbkdf2();var repo=new RepositorioIdentidadeMysql(banco,senhas);
            if(argumentos.length==1&&argumentos[0].equals("--inicializar")){
                var console=System.console();if(console==null)throw new IllegalStateException("Execute em um terminal interativo para informar a senha sem exibi-la.");
                String cpf=ValidacaoPessoa.cpf(console.readLine("CPF do primeiro coordenador: "));
                String nome=console.readLine("Nome: "),email=console.readLine("E-mail: "),login=ServicoIdentidade.login(console.readLine("Login: "));
                ValidacaoPessoa.dados(nome,email,"");char[] senha=console.readPassword("Senha inicial (mínimo 8 caracteres): ");
                try{repo.inicializar(cpf,nome.trim(),email.trim(),login,senhas.gerar(senha));System.out.println("Conta inicial criada. Abra a aplicação e entre com suas credenciais.");}finally{if(senha!=null)Arrays.fill(senha,'\0');}return;
            }
            if(argumentos.length!=0)throw new IllegalArgumentException("Use --migrar, --inicializar ou nenhum argumento para abrir.");
            var identidade=new ServicoIdentidade(repo,senhas,Clock.systemUTC());
            var alunos=new RepositorioAlunosMysql(banco);var professores=new RepositorioProfessoresMysql(banco);
            SwingUtilities.invokeLater(()->{
                var dialogos=new DialogosJOptionPane();
                java.util.function.BiFunction<Sessao,Boolean,JComponent> abrirAcademico=(sessao,aluno)->{
                    var acesso=new AcessoAcademicoAutenticado(identidade,sessao,alunos,professores);long autor=sessao.usuarioId();
                    if(!aluno)return new FluxoProfessores(new GestaoProfessores(autor,acesso,acesso,acesso,professores),dialogos,"SCOA · MySQL · operador autenticado");
                    var cadastrar=new CadastrarAluno(acesso,alunos);var consultar=new ConsultarAluno(acesso,alunos);
                    return new FluxoAlunos(new CadastroAlunoPorCpf(autor,acesso,acesso,cadastrar),new ControladorAlunos(autor,cadastrar,consultar,new AtualizarAluno(acesso,alunos)),dialogos,"SCOA · MySQL · operador autenticado",new GestaoFichaAluno(autor,consultar,acesso,acesso));
                };
                java.util.function.BiFunction<Sessao,br.edu.scoa.academico.aplicacao.curriculo.TipoCatalogo,JComponent> abrirCatalogo=(sessao,tipo)->new br.edu.scoa.academico.apresentacao.curriculo.FluxoCatalogo(new br.edu.scoa.academico.aplicacao.curriculo.GestaoCatalogo(identidade,sessao,new RepositorioCatalogoMysql(banco),Clock.systemUTC()),tipo,dialogos);
                java.util.function.Function<Sessao,JComponent> abrirMatrizes=sessao->new br.edu.scoa.academico.apresentacao.curriculo.FluxoMatrizes(new br.edu.scoa.academico.aplicacao.curriculo.GestaoMatrizes(identidade,sessao,new RepositorioMatrizesMysql(banco),new RepositorioCatalogoMysql(banco),Clock.systemUTC()),dialogos);
                java.util.function.Function<Sessao,JComponent> abrirPeriodos=sessao->new br.edu.scoa.academico.apresentacao.curriculo.FluxoPeriodos(new br.edu.scoa.academico.aplicacao.curriculo.GestaoPeriodos(identidade,sessao,new RepositorioPeriodosMysql(banco),Clock.systemUTC()),dialogos);
                java.util.function.Function<Sessao,JComponent> abrirTurmas=sessao->new br.edu.scoa.academico.apresentacao.turmas.FluxoTurmas(new br.edu.scoa.academico.aplicacao.turmas.GestaoTurmas(identidade,sessao,new RepositorioTurmasMysql(banco),new RepositorioPeriodosMysql(banco),new RepositorioCatalogoMysql(banco),professores,Clock.systemUTC()),dialogos);
                java.util.function.BiFunction<Sessao,br.edu.scoa.academico.dominio.identidade.Conta,JComponent> abrirFinanceiro=(sessao,conta)->{
                    var acesso=new AcessoFinanceiroAutenticado(identidade,sessao);
                    var fabrica=new FabricaPainelFinanceiro(fonteFinanceira,acesso,acesso);
                    if(conta.perfil()==Perfil.COORDENADOR){
                        ConsultaInscricoesAcademicas inscricoes=(matriculaId,periodoId)->{
                            throw new br.edu.scoa.financeiro.dominio.FalhaFinanceiro(br.edu.scoa.financeiro.dominio.FalhaFinanceiro.Codigo.INDISPONIVEL,"consulta de inscrições acadêmicas não integrada");
                        };
                        return fabrica.criarPainel(sessao.usuarioId(),sessao.pessoaId(),acesso,acesso,inscricoes,acesso,acesso,acesso);
                    }
                    if(conta.perfil()==Perfil.ALUNO)return fabrica.criarConsultaCobrancas(sessao.usuarioId(),sessao.pessoaId());
                    var semAcesso=new JPanel(new java.awt.BorderLayout());
                    semAcesso.add(new JLabel("Seu perfil ainda não tem acesso ao Financeiro."),java.awt.BorderLayout.NORTH);
                    return semAcesso;
                };
                var painel=new PainelIdentidade(identidade,dialogos,abrirAcademico,abrirCatalogo,abrirMatrizes,abrirPeriodos,abrirTurmas,abrirFinanceiro);
                var janela=new JFrame("SCOA — Acadêmico persistente");janela.setContentPane(painel);janela.setSize(860,780);janela.setMinimumSize(new java.awt.Dimension(800,720));janela.setLocationRelativeTo(null);janela.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                janela.addWindowListener(new java.awt.event.WindowAdapter(){public void windowClosing(java.awt.event.WindowEvent e){painel.encerrar();}});janela.setVisible(true);
            });
        }catch(Exception e){System.err.println(e instanceof FalhaIdentidade f?MensagensIdentidade.erro(f):"Não foi possível iniciar. Confira ambiente, banco e migrações. Nenhuma credencial será exibida.");System.exit(1);}
    }

    private static MysqlDataSource fonteFinanceira(Map<String,String> ambiente){
        var fonte=new MysqlDataSource();
        var url=ambiente.get("SCOA_DB_URL");
        url=parametro(url,"sslMode","REQUIRED");
        url=parametro(url,"connectionTimeZone","UTC");
        url=parametro(url,"forceConnectionTimeZoneToSession","true");
        url=parametro(url,"connectTimeout","5000");
        url=parametro(url,"socketTimeout","10000");
        fonte.setURL(url);
        fonte.setUser(ambiente.get("SCOA_DB_USER"));
        fonte.setPassword(ambiente.get("SCOA_DB_PASSWORD"));
        return fonte;
    }
    private static String parametro(String url,String nome,String valor){
        var parametro="(?i)([?&])"+java.util.regex.Pattern.quote(nome)+"=[^&]*";
        var base=url.replaceAll(parametro,"").replace("?&","?").replace("&&","&");
        if(base.endsWith("?")||base.endsWith("&"))base=base.substring(0,base.length()-1);
        return base+(base.contains("?")?"&":"?")+nome+"="+valor;
    }
}
