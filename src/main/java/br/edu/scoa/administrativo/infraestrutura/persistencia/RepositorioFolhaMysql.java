package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.*;
import br.edu.scoa.administrativo.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;

import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;

public final class RepositorioFolhaMysql implements RepositorioFolha {
    private final ConfiguracaoBanco banco;

    public RepositorioFolhaMysql(ConfiguracaoBanco banco) { this.banco = java.util.Objects.requireNonNull(banco); }

    @Override public ParametroRemuneratorio salvarParametro(ParametroRemuneratorio p) {
        try { return transacao(c -> {
            bloquearFuncionario(c, p.funcionarioId());
            Operacao op = operacao(c,p.operacaoId());
            if (op != null) {
                if (!"PARAMETRO".equals(op.acao)) return conflitoOperacao();
                ParametroRemuneratorio existente = parametroPorOperacao(c, p.operacaoId());
                return existente != null && mesmoParametro(existente,p) ? existente : conflitoOperacao();
            }
            validarSemSobreposicao(c, p);
            String sql = "INSERT INTO parametro_remuneratorio(funcionario_id,salario_base,vigente_desde,vigente_ate,origem,autor_id,instante_utc,operacao_id) VALUES(?,?,?,?,?,?,?,?)";
            long id;
            try (var q = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                q.setLong(1,p.funcionarioId()); q.setBigDecimal(2,p.salarioBase()); q.setDate(3,Date.valueOf(p.vigenteDesde()));
                dataNula(q,4,p.vigenteAte()); q.setString(5,p.origem()); q.setLong(6,p.autorId());
                q.setTimestamp(7,Timestamp.from(p.instanteUtc())); q.setString(8,p.operacaoId()); q.executeUpdate();
                try (var k=q.getGeneratedKeys()) { if(!k.next()) throw new SQLException("ID do parâmetro ausente."); id=k.getLong(1); }
            }
            inserirOperacao(c,p.operacaoId(),"PARAMETRO",null,p.funcionarioId(),id,p.autorId(),p.instanteUtc(),p.origem());
            return comId(p,id);
        }); } catch (ChaveUnicaException e) { return recuperarParametro(p, e); }
    }

    @Override public RubricaRemuneratoria salvarRubrica(RubricaRemuneratoria r) {
        try { return transacao(c -> {
            bloquearFuncionario(c, r.funcionarioId());
            Operacao op = operacao(c,r.operacaoId());
            if (op != null) {
                if (!"RUBRICA".equals(op.acao)) return conflitoOperacao();
                RubricaRemuneratoria existente = rubricaPorOperacao(c, r.operacaoId());
                return existente != null && mesmaRubrica(existente,r) ? existente : conflitoOperacao();
            }
            String sql = "INSERT INTO rubrica_remuneratoria(funcionario_id,tipo,codigo,descricao,valor,vigente_desde,vigente_ate,origem,autor_id,instante_utc,operacao_id) VALUES(?,?,?,?,?,?,?,?,?,?,?)";
            long id;
            try (var q = c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
                q.setLong(1,r.funcionarioId()); q.setString(2,r.tipo().name()); q.setString(3,r.codigo()); q.setString(4,r.descricao());
                q.setBigDecimal(5,r.valor()); q.setDate(6,Date.valueOf(r.vigenteDesde())); dataNula(q,7,r.vigenteAte());
                q.setString(8,r.origem()); q.setLong(9,r.autorId()); q.setTimestamp(10,Timestamp.from(r.instanteUtc()));
                q.setString(11,r.operacaoId()); q.executeUpdate();
                try (var k=q.getGeneratedKeys()) { if(!k.next()) throw new SQLException("ID da rubrica ausente."); id=k.getLong(1); }
            }
            inserirOperacao(c,r.operacaoId(),"RUBRICA",null,r.funcionarioId(),id,r.autorId(),r.instanteUtc(),r.origem());
            return comId(r,id);
        }); } catch (ChaveUnicaException e) { return recuperarRubrica(r, e); }
    }

    @Override public Optional<ParametroRemuneratorio> consultarParametroVigente(long funcionarioId, CompetenciaFolha competencia) {
        LocalDate referencia=competencia.valor().atDay(1);
        try(var c=banco.abrir(); var q=c.prepareStatement("SELECT * FROM parametro_remuneratorio WHERE funcionario_id=? AND vigente_desde<=? AND (vigente_ate IS NULL OR vigente_ate>=?) ORDER BY id")) {
            q.setLong(1,funcionarioId); q.setDate(2,Date.valueOf(referencia)); q.setDate(3,Date.valueOf(referencia));
            try(var r=q.executeQuery()) { if(!r.next()) return Optional.empty(); var primeiro=parametro(r); if(r.next()) throw new IllegalStateException("Mais de um parâmetro remuneratório vigente para o funcionário."); return Optional.of(primeiro); }
        } catch(SQLException e) { throw falha(e); }
    }

    @Override public List<RubricaRemuneratoria> listarRubricasVigentes(long funcionarioId, CompetenciaFolha competencia) {
        LocalDate referencia=competencia.valor().atDay(1); var itens=new ArrayList<RubricaRemuneratoria>();
        try(var c=banco.abrir(); var q=c.prepareStatement("SELECT * FROM rubrica_remuneratoria WHERE funcionario_id=? AND vigente_desde<=? AND (vigente_ate IS NULL OR vigente_ate>=?) ORDER BY id")) {
            q.setLong(1,funcionarioId); q.setDate(2,Date.valueOf(referencia)); q.setDate(3,Date.valueOf(referencia));
            try(var r=q.executeQuery()) { while(r.next()) itens.add(rubrica(r)); }
            return List.copyOf(itens);
        } catch(SQLException e) { throw falha(e); }
    }

    @Override public List<Funcionario> listarFuncionarios() {
        var itens=new ArrayList<Funcionario>();
        try(var c=banco.abrir(); var q=c.prepareStatement("SELECT id,pessoa_id,centro_custo_id,ativo,tipo_vinculo FROM funcionario ORDER BY id"); var r=q.executeQuery()) {
            while(r.next()) itens.add(new Funcionario(r.getLong("id"),r.getLong("pessoa_id"),r.getLong("centro_custo_id"),r.getBoolean("ativo"),TipoVinculoFuncionario.valueOf(r.getString("tipo_vinculo"))));
            return List.copyOf(itens);
        } catch(SQLException e) { throw falha(e); }
    }

    @Override public Optional<CalculoFolha> consultarCalculoPorOperacao(String operacaoId) {
        try(var c=banco.abrir(); var q=c.prepareStatement("SELECT acao,entidade_id FROM operacao_folha WHERE operacao_id=?")) {
            q.setString(1,operacaoId);
            try(var r=q.executeQuery()) {
                if(!r.next()) return Optional.empty();
                if(!"CALCULO".equals(r.getString(1))) throw new IllegalStateException("Identificador de operação já usado por outra ação de folha.");
                return Optional.ofNullable(carregarCalculo(c,r.getLong(2)));
            }
        } catch(SQLException e) { throw falha(e); }
    }

    @Override public Optional<CalculoFolha> consultarCalculoAtivo(CompetenciaFolha competencia) {
        try(var c=banco.abrir(); var q=c.prepareStatement("SELECT cf.id FROM competencia_folha x JOIN calculo_folha cf ON cf.competencia=x.competencia AND cf.versao=x.versao_ativa WHERE x.competencia=? AND x.versao_ativa>0")) {
            q.setDate(1,Date.valueOf(competencia.valor().atDay(1)));
            try(var r=q.executeQuery()) { return r.next()?Optional.ofNullable(carregarCalculo(c,r.getLong(1))):Optional.empty(); }
        } catch(SQLException e) { throw falha(e); }
    }

    @Override public boolean competenciaValidada(CompetenciaFolha competencia) {
        try(var c=banco.abrir(); var q=c.prepareStatement("SELECT validada FROM competencia_folha WHERE competencia=?")) {
            q.setDate(1,Date.valueOf(competencia.valor().atDay(1)));
            try(var r=q.executeQuery()) { return r.next() && r.getBoolean(1); }
        } catch(SQLException e) { throw falha(e); }
    }

    @Override public ValidacaoFolha validar(CompetenciaFolha competencia, long validadorId, Instant instanteUtc,
                                             String origem, String operacaoId) {
        LocalDate data = Objects.requireNonNull(competencia).valor().atDay(1);
        Instant instante = Objects.requireNonNull(instanteUtc);
        String origemN = ParametroRemuneratorio.texto(origem, "Origem");
        String operacaoN = ParametroRemuneratorio.operacao(operacaoId);
        try {
            return transacao(c -> {
                int versaoAtiva;
                boolean validada;
                try (var q=c.prepareStatement("SELECT versao_ativa,validada FROM competencia_folha WHERE competencia=? FOR UPDATE")) {
                    q.setDate(1, Date.valueOf(data));
                    try (var r=q.executeQuery()) {
                        if (!r.next()) throw new IllegalArgumentException("Não existe cálculo para a competência.");
                        versaoAtiva=r.getInt(1); validada=r.getBoolean(2);
                    }
                }
                Operacao existente=operacao(c,operacaoN);
                if (existente!=null) return validacaoIdempotente(c, existente, competencia, validadorId, origemN);
                if (validada) throw new IllegalStateException("Competência já validada.");
                if (versaoAtiva<=0) throw new IllegalArgumentException("Não existe cálculo para a competência.");
                CalculoFolha calculo=calcularPorVersao(c,data,versaoAtiva);
                if (calculo==null || !calculo.ativo()) throw new IllegalStateException("Cálculo ativo da competência não encontrado.");

                long id;
                try (var q=c.prepareStatement("INSERT INTO validacao_folha(competencia,calculo_id,versao_calculo,validador_id,instante_utc,origem,operacao_id) VALUES(?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                    q.setDate(1,Date.valueOf(data)); q.setLong(2,calculo.id()); q.setInt(3,calculo.versao()); q.setLong(4,validadorId);
                    q.setTimestamp(5,Timestamp.from(instante)); q.setString(6,origemN); q.setString(7,operacaoN); q.executeUpdate();
                    try (var k=q.getGeneratedKeys()) { if(!k.next()) throw new SQLException("ID da validação ausente."); id=k.getLong(1); }
                }
                try (var q=c.prepareStatement("UPDATE competencia_folha SET validada=TRUE WHERE competencia=? AND validada=FALSE")) {
                    q.setDate(1,Date.valueOf(data));
                    if(q.executeUpdate()!=1) throw new IllegalStateException("Competência já validada por outra operação.");
                }
                inserirOperacao(c,operacaoN,"VALIDACAO",data,null,id,validadorId,instante,origemN);
                return new ValidacaoFolha(id,competencia,calculo.id(),calculo.versao(),validadorId,instante,origemN,operacaoN);
            });
        } catch (ChaveUnicaException e) { return recuperarValidacao(competencia,validadorId,origemN,operacaoN,e); }
    }

    @Override public Optional<ResultadoFolhaFuncionario> consultarResultadoValidado(CompetenciaFolha competencia,long funcionarioId) {
        try (var c=banco.abrir()) {
            PacoteValidado pacote=carregarPacoteValidado(c,competencia,false,false);
            if (pacote==null) return Optional.empty();
            return pacote.calculo.resultados().stream().filter(r->r.funcionarioId()==funcionarioId).findFirst();
        } catch(SQLException e) { throw falha(e); }
    }

    @Override public ConsolidadoFolha emitirConsolidado(CompetenciaFolha competencia,long autorId,Instant instanteUtc,
                                                         String origem,String operacaoId) {
        LocalDate data=Objects.requireNonNull(competencia).valor().atDay(1);
        Instant instante=Objects.requireNonNull(instanteUtc); String origemN=ParametroRemuneratorio.texto(origem,"Origem");
        String operacaoN=ParametroRemuneratorio.operacao(operacaoId);
        try {
            return transacao(c -> {
                PacoteValidado pacote=carregarPacoteValidado(c,competencia,true,true);
                Operacao existente=operacao(c,operacaoN);
                if(existente!=null) return consolidadoIdempotente(c,existente,pacote,autorId,origemN);
                EmissaoFolha emissao=inserirEmissao(c,pacote.validacao,EmissaoFolha.Tipo.CONSOLIDADO,null,null,autorId,instante,origemN,operacaoN);
                inserirOperacao(c,operacaoN,"EMISSAO_CONSOLIDADO",data,null,emissao.id(),autorId,instante,origemN);
                return consolidado(pacote.validacao,pacote.calculo,emissao);
            });
        } catch(ChaveUnicaException e) { return recuperarConsolidado(competencia,autorId,origemN,operacaoN,e); }
    }

    @Override public DemonstrativoFolha emitirDemonstrativo(CompetenciaFolha competencia,long funcionarioId,long autorId,
                                                             Instant instanteUtc,String origem,String operacaoId) {
        LocalDate data=Objects.requireNonNull(competencia).valor().atDay(1);
        Instant instante=Objects.requireNonNull(instanteUtc); String origemN=ParametroRemuneratorio.texto(origem,"Origem");
        String operacaoN=ParametroRemuneratorio.operacao(operacaoId);
        try {
            return transacao(c -> {
                PacoteValidado pacote=carregarPacoteValidado(c,competencia,true,true);
                Operacao existente=operacao(c,operacaoN);
                if(existente!=null) return demonstrativoIdempotente(c,existente,pacote,funcionarioId,autorId,origemN);
                ResultadoFolhaFuncionario resultado=pacote.calculo.resultados().stream()
                        .filter(r->r.funcionarioId()==funcionarioId).findFirst()
                        .filter(ResultadoFolhaFuncionario::elegivel)
                        .orElseThrow(()->new IllegalArgumentException("Demonstrativo indisponível para este funcionário."));
                long resultadoId=idResultado(c,pacote.calculo.id(),funcionarioId);
                EmissaoFolha emissao=inserirEmissao(c,pacote.validacao,EmissaoFolha.Tipo.DEMONSTRATIVO,funcionarioId,resultadoId,autorId,instante,origemN,operacaoN);
                inserirOperacao(c,operacaoN,"EMISSAO_DEMONSTRATIVO",data,funcionarioId,emissao.id(),autorId,instante,origemN);
                return demonstrativo(pacote.validacao,pacote.calculo,resultado,emissao);
            });
        } catch(ChaveUnicaException e) { return recuperarDemonstrativo(competencia,funcionarioId,autorId,origemN,operacaoN,e); }
    }

    @Override public CalculoFolha calcular(CompetenciaFolha competenciaObjeto, long autorId, Instant instanteUtc,
            String origem, String operacaoId, Map<Long, Boolean> cadastroCompletoPorPessoa) {
        var competencia = Objects.requireNonNull(competenciaObjeto);
        var dataCompetencia = competencia.valor().atDay(1);
        var instante = Objects.requireNonNull(instanteUtc);
        var origemNormalizada = ParametroRemuneratorio.texto(origem, "Origem");
        var operacaoNormalizada = ParametroRemuneratorio.operacao(operacaoId);
        var completude = Map.copyOf(cadastroCompletoPorPessoa);
        return transacao(c -> {
            try(var q=c.prepareStatement("INSERT INTO competencia_folha(competencia) VALUES(?) ON DUPLICATE KEY UPDATE competencia=VALUES(competencia)")) { q.setDate(1,Date.valueOf(dataCompetencia)); q.executeUpdate(); }
            int versaoAtiva; boolean validada;
            try(var q=c.prepareStatement("SELECT versao_ativa,validada FROM competencia_folha WHERE competencia=? FOR UPDATE")) {
                q.setDate(1,Date.valueOf(dataCompetencia)); try(var r=q.executeQuery()) { r.next(); versaoAtiva=r.getInt(1); validada=r.getBoolean(2); }
            }
            Operacao existente=operacao(c,operacaoNormalizada);
            if(existente!=null) {
                if(!"CALCULO".equals(existente.acao) || !dataCompetencia.equals(existente.competencia)
                        || existente.autorId!=autorId || !existente.origem.equals(origemNormalizada)) throw new IllegalStateException("Operação de folha reutilizada com dados diferentes.");
                CalculoFolha salvo=carregarCalculo(c,existente.entidadeId);
                if(salvo==null) throw new IllegalStateException("Operação aponta para cálculo ausente.");
                return salvo;
            }
            if(validada) throw new IllegalStateException("Competência já validada; recálculo bloqueado.");

            // Ordem de bloqueio global: competência, funcionários por ID, parâmetros e rubricas.
            // Escritas de parâmetros/rubricas bloqueiam primeiro a mesma linha de funcionário.
            var funcionariosBloqueados = new ArrayList<Funcionario>();
            try(var q=c.prepareStatement("SELECT id,pessoa_id,centro_custo_id,ativo,tipo_vinculo FROM funcionario ORDER BY id FOR UPDATE"); var r=q.executeQuery()) {
                while(r.next()) funcionariosBloqueados.add(new Funcionario(r.getLong("id"),r.getLong("pessoa_id"),r.getLong("centro_custo_id"),r.getBoolean("ativo"),TipoVinculoFuncionario.valueOf(r.getString("tipo_vinculo"))));
            }
            var pessoasAtuais = funcionariosBloqueados.stream().map(Funcionario::pessoaId).collect(java.util.stream.Collectors.toSet());
            if (!pessoasAtuais.equals(completude.keySet())) throw new IllegalStateException("Quadro funcional mudou durante a consulta de completude; repita o cálculo.");
            var resultados = new ArrayList<ResultadoFolhaFuncionario>();
            for (var funcionario : funcionariosBloqueados) {
                var parametro = parametroVigente(c, funcionario.id(), competencia);
                var rubricas = rubricasVigentes(c, funcionario.id(), competencia);
                resultados.add(CalculadoraFolha.calcular(funcionario, Boolean.TRUE.equals(completude.get(funcionario.pessoaId())), competencia, parametro, rubricas));
            }
            var totalBruto = somar(resultados, ResultadoFolhaFuncionario::bruto);
            var totalDescontos = somar(resultados, ResultadoFolhaFuncionario::totalDescontos);
            var totalLiquido = somar(resultados, ResultadoFolhaFuncionario::liquido);
            var solicitado = new CalculoFolha(0, competencia, 1, true, autorId, instante, origemNormalizada,
                    operacaoNormalizada, resultados, totalBruto, totalDescontos, totalLiquido);
            int versao=versaoAtiva+1;
            try(var q=c.prepareStatement("UPDATE calculo_folha SET ativo=FALSE WHERE competencia=? AND ativo=TRUE")) { q.setDate(1,Date.valueOf(dataCompetencia)); q.executeUpdate(); }
            long id;
            try(var q=c.prepareStatement("INSERT INTO calculo_folha(competencia,versao,ativo,autor_id,instante_utc,origem,operacao_id,total_bruto,total_descontos,total_liquido) VALUES(?,?,TRUE,?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                q.setDate(1,Date.valueOf(dataCompetencia)); q.setInt(2,versao); q.setLong(3,solicitado.autorId()); q.setTimestamp(4,Timestamp.from(solicitado.instanteUtc()));
                q.setString(5,solicitado.origem()); q.setString(6,solicitado.operacaoId()); q.setBigDecimal(7,solicitado.totalBruto()); q.setBigDecimal(8,solicitado.totalDescontos()); q.setBigDecimal(9,solicitado.totalLiquido()); q.executeUpdate();
                try(var k=q.getGeneratedKeys()) { if(!k.next()) throw new SQLException("ID do cálculo ausente."); id=k.getLong(1); }
            }
            for(var item:solicitado.resultados()) inserirResultado(c,id,item);
            try(var q=c.prepareStatement("UPDATE competencia_folha SET versao_ativa=? WHERE competencia=?")) { q.setInt(1,versao); q.setDate(2,Date.valueOf(dataCompetencia)); q.executeUpdate(); }
            inserirOperacao(c,solicitado.operacaoId(),"CALCULO",dataCompetencia,null,id,solicitado.autorId(),solicitado.instanteUtc(),solicitado.origem());
            return new CalculoFolha(id,solicitado.competencia(),versao,true,solicitado.autorId(),solicitado.instanteUtc(),solicitado.origem(),solicitado.operacaoId(),solicitado.resultados(),solicitado.totalBruto(),solicitado.totalDescontos(),solicitado.totalLiquido());
        });
    }

    private static BigDecimal somar(List<ResultadoFolhaFuncionario> resultados, java.util.function.Function<ResultadoFolhaFuncionario, BigDecimal> campo) {
        return CalculoFolha.moeda(resultados.stream().filter(ResultadoFolhaFuncionario::elegivel).map(campo).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static CalculoFolha calcularPorVersao(Connection c,LocalDate competencia,int versao) throws SQLException {
        try(var q=c.prepareStatement("SELECT id FROM calculo_folha WHERE competencia=? AND versao=? AND ativo=TRUE")) {
            q.setDate(1,Date.valueOf(competencia)); q.setInt(2,versao);
            try(var r=q.executeQuery()) { return r.next()?carregarCalculo(c,r.getLong(1)):null; }
        }
    }

    private static PacoteValidado carregarPacoteValidado(Connection c,CompetenciaFolha competencia,
                                                          boolean bloquear,boolean exigir) throws SQLException {
        LocalDate data=Objects.requireNonNull(competencia).valor().atDay(1);
        int versao; boolean validada;
        try(var q=c.prepareStatement("SELECT versao_ativa,validada FROM competencia_folha WHERE competencia=?"+(bloquear?" FOR UPDATE":""))) {
            q.setDate(1,Date.valueOf(data));
            try(var r=q.executeQuery()) {
                if(!r.next()) { if(exigir) throw new IllegalStateException("Competência ainda não foi validada."); return null; }
                versao=r.getInt(1); validada=r.getBoolean(2);
            }
        }
        if(!validada || versao<=0) { if(exigir) throw new IllegalStateException("Somente cálculo validado pode ser emitido."); return null; }
        ValidacaoFolha validacao=validacaoPorCompetencia(c,data);
        if(validacao==null || validacao.versaoCalculo()!=versao) throw new IllegalStateException("Validação não corresponde ao cálculo ativo.");
        CalculoFolha calculo=carregarCalculo(c,validacao.calculoId());
        if(calculo==null || !calculo.ativo() || !calculo.competencia().equals(competencia) || calculo.versao()!=versao)
            throw new IllegalStateException("Cálculo validado não está disponível.");
        return new PacoteValidado(validacao,calculo);
    }

    private static ValidacaoFolha validacaoPorCompetencia(Connection c,LocalDate data) throws SQLException {
        try(var q=c.prepareStatement("SELECT * FROM validacao_folha WHERE competencia=?")) {
            q.setDate(1,Date.valueOf(data)); try(var r=q.executeQuery()) { return r.next()?validacao(r):null; }
        }
    }

    private static ValidacaoFolha validacaoPorId(Connection c,long id) throws SQLException {
        try(var q=c.prepareStatement("SELECT * FROM validacao_folha WHERE id=?")) {
            q.setLong(1,id); try(var r=q.executeQuery()) { return r.next()?validacao(r):null; }
        }
    }

    private static ValidacaoFolha validacao(ResultSet r) throws SQLException {
        LocalDate data=r.getDate("competencia").toLocalDate();
        return new ValidacaoFolha(r.getLong("id"),new CompetenciaFolha(java.time.YearMonth.from(data)),
                r.getLong("calculo_id"),r.getInt("versao_calculo"),r.getLong("validador_id"),
                r.getTimestamp("instante_utc").toInstant(),r.getString("origem"),r.getString("operacao_id"));
    }

    private static ValidacaoFolha validacaoIdempotente(Connection c,Operacao op,CompetenciaFolha competencia,
                                                        long autor,String origem) throws SQLException {
        if(!"VALIDACAO".equals(op.acao) || !competencia.valor().atDay(1).equals(op.competencia)
                || op.funcionarioId!=null || op.autorId!=autor || !op.origem.equals(origem)) return conflitoOperacao();
        ValidacaoFolha salvo=validacaoPorId(c,op.entidadeId);
        if(salvo==null || !salvo.competencia().equals(competencia) || salvo.validadorId()!=autor || !salvo.origem().equals(origem))
            return conflitoOperacao();
        return salvo;
    }

    private static EmissaoFolha inserirEmissao(Connection c,ValidacaoFolha validacao,EmissaoFolha.Tipo tipo,
                                                Long funcionarioId,Long resultadoId,long autor,Instant instante,
                                                String origem,String operacaoId) throws SQLException {
        long id;
        try(var q=c.prepareStatement("INSERT INTO emissao_folha(validacao_id,tipo,funcionario_id,resultado_id,autor_id,instante_utc,origem,operacao_id) VALUES(?,?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
            q.setLong(1,validacao.id()); q.setString(2,tipo.name());
            if(funcionarioId==null) q.setNull(3,java.sql.Types.BIGINT); else q.setLong(3,funcionarioId);
            if(resultadoId==null) q.setNull(4,java.sql.Types.BIGINT); else q.setLong(4,resultadoId);
            q.setLong(5,autor); q.setTimestamp(6,Timestamp.from(instante)); q.setString(7,origem); q.setString(8,operacaoId); q.executeUpdate();
            try(var k=q.getGeneratedKeys()) { if(!k.next()) throw new SQLException("ID da emissão ausente."); id=k.getLong(1); }
        }
        return new EmissaoFolha(id,validacao.id(),tipo,funcionarioId,autor,instante,origem,operacaoId);
    }

    private static EmissaoFolha emissaoPorId(Connection c,long id) throws SQLException {
        try(var q=c.prepareStatement("SELECT * FROM emissao_folha WHERE id=?")) {
            q.setLong(1,id); try(var r=q.executeQuery()) {
                if(!r.next()) return null;
                long funcionario=r.getLong("funcionario_id"); Long funcionarioId=r.wasNull()?null:funcionario;
                return new EmissaoFolha(r.getLong("id"),r.getLong("validacao_id"),EmissaoFolha.Tipo.valueOf(r.getString("tipo")),
                        funcionarioId,r.getLong("autor_id"),r.getTimestamp("instante_utc").toInstant(),r.getString("origem"),r.getString("operacao_id"));
            }
        }
    }

    private static long idResultado(Connection c,long calculoId,long funcionarioId) throws SQLException {
        try(var q=c.prepareStatement("SELECT id FROM resultado_folha_funcionario WHERE calculo_id=? AND funcionario_id=? AND elegivel=TRUE")) {
            q.setLong(1,calculoId); q.setLong(2,funcionarioId);
            try(var r=q.executeQuery()) { if(!r.next()) throw new IllegalArgumentException("Demonstrativo indisponível para este funcionário."); return r.getLong(1); }
        }
    }

    private static ConsolidadoFolha consolidado(PacoteValidado pacote,EmissaoFolha emissao) {
        return consolidado(pacote.validacao,pacote.calculo,emissao);
    }
    private static ConsolidadoFolha consolidado(ValidacaoFolha validacao,CalculoFolha calculo,EmissaoFolha emissao) {
        var elegiveis=calculo.resultados().stream().filter(ResultadoFolhaFuncionario::elegivel).toList();
        var excluidos=calculo.resultados().stream().filter(r->!r.elegivel()).toList();
        return new ConsolidadoFolha(validacao,emissao,calculo.id(),calculo.versao(),elegiveis,excluidos,
                calculo.totalBruto(),calculo.totalDescontos(),calculo.totalLiquido());
    }
    private static DemonstrativoFolha demonstrativo(ValidacaoFolha validacao,CalculoFolha calculo,
                                                     ResultadoFolhaFuncionario resultado,EmissaoFolha emissao) {
        return new DemonstrativoFolha(validacao,emissao,calculo.id(),calculo.versao(),resultado);
    }

    private static ConsolidadoFolha consolidadoIdempotente(Connection c,Operacao op,PacoteValidado pacote,
                                                             long autor,String origem) throws SQLException {
        validarOperacao(op,"EMISSAO_CONSOLIDADO",pacote.validacao.competencia(),null,autor,origem);
        EmissaoFolha emissao=emissaoPorId(c,op.entidadeId);
        if(emissao==null || emissao.tipo()!=EmissaoFolha.Tipo.CONSOLIDADO || emissao.validacaoId()!=pacote.validacao.id()) return conflitoOperacao();
        return consolidado(pacote,emissao);
    }

    private static DemonstrativoFolha demonstrativoIdempotente(Connection c,Operacao op,PacoteValidado pacote,
                                                                 long funcionarioId,long autor,String origem) throws SQLException {
        validarOperacao(op,"EMISSAO_DEMONSTRATIVO",pacote.validacao.competencia(),funcionarioId,autor,origem);
        EmissaoFolha emissao=emissaoPorId(c,op.entidadeId);
        if(emissao==null || emissao.tipo()!=EmissaoFolha.Tipo.DEMONSTRATIVO || emissao.validacaoId()!=pacote.validacao.id()
                || !Long.valueOf(funcionarioId).equals(emissao.funcionarioId())) return conflitoOperacao();
        ResultadoFolhaFuncionario resultado=pacote.calculo.resultados().stream()
                .filter(r->r.funcionarioId()==funcionarioId && r.elegivel()).findFirst()
                .orElseThrow(()->new IllegalStateException("Demonstrativo validado não encontrado."));
        return demonstrativo(pacote.validacao,pacote.calculo,resultado,emissao);
    }

    private static void validarOperacao(Operacao op,String acao,CompetenciaFolha competencia,Long funcionarioId,
                                        long autor,String origem) {
        if(!acao.equals(op.acao) || !competencia.valor().atDay(1).equals(op.competencia)
                || !Objects.equals(funcionarioId,op.funcionarioId) || op.autorId!=autor || !op.origem.equals(origem))
            conflitoOperacao();
    }

    private ValidacaoFolha recuperarValidacao(CompetenciaFolha competencia,long autor,String origem,String operacao,ChaveUnicaException original) {
        for(int tentativa=0;tentativa<5;tentativa++) try(var c=banco.abrir()) {
            Operacao op=operacao(c,operacao); if(op!=null) return validacaoIdempotente(c,op,competencia,autor,origem);
            aguardarRecuperacao(tentativa);
        } catch(SQLException e) { throw falha(e); }
        throw original;
    }
    private ConsolidadoFolha recuperarConsolidado(CompetenciaFolha competencia,long autor,String origem,String operacao,ChaveUnicaException original) {
        for(int tentativa=0;tentativa<5;tentativa++) try(var c=banco.abrir()) {
            Operacao op=operacao(c,operacao); if(op!=null) { var pacote=carregarPacoteValidado(c,competencia,false,true); return consolidadoIdempotente(c,op,pacote,autor,origem); }
            aguardarRecuperacao(tentativa);
        } catch(SQLException e) { throw falha(e); }
        throw original;
    }
    private DemonstrativoFolha recuperarDemonstrativo(CompetenciaFolha competencia,long funcionarioId,long autor,String origem,String operacao,ChaveUnicaException original) {
        for(int tentativa=0;tentativa<5;tentativa++) try(var c=banco.abrir()) {
            Operacao op=operacao(c,operacao); if(op!=null) { var pacote=carregarPacoteValidado(c,competencia,false,true); return demonstrativoIdempotente(c,op,pacote,funcionarioId,autor,origem); }
            aguardarRecuperacao(tentativa);
        } catch(SQLException e) { throw falha(e); }
        throw original;
    }

    private ParametroRemuneratorio recuperarParametro(ParametroRemuneratorio p, ChaveUnicaException original) {
        for (int tentativa=0; tentativa<5; tentativa++) {
            try (var c=banco.abrir()) {
                var op=operacao(c,p.operacaoId());
                if(op!=null) { if(!"PARAMETRO".equals(op.acao)) return conflitoOperacao(); var salvo=parametroPorOperacao(c,p.operacaoId()); return salvo!=null&&mesmoParametro(salvo,p)?salvo:conflitoOperacao(); }
            }
            catch(SQLException e) { throw falha(e); }
            aguardarRecuperacao(tentativa);
        }
        throw original;
    }
    private RubricaRemuneratoria recuperarRubrica(RubricaRemuneratoria r, ChaveUnicaException original) {
        for (int tentativa=0; tentativa<5; tentativa++) {
            try (var c=banco.abrir()) {
                var op=operacao(c,r.operacaoId());
                if(op!=null) { if(!"RUBRICA".equals(op.acao)) return conflitoOperacao(); var salvo=rubricaPorOperacao(c,r.operacaoId()); return salvo!=null&&mesmaRubrica(salvo,r)?salvo:conflitoOperacao(); }
            }
            catch(SQLException e) { throw falha(e); }
            aguardarRecuperacao(tentativa);
        }
        throw original;
    }
    private static void aguardarRecuperacao(int tentativa) {
        if(tentativa==4) return;
        try { Thread.sleep(20L); } catch(InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException("Recuperação de operação interrompida.",e); }
    }

    private static void bloquearFuncionario(Connection c,long funcionarioId) throws SQLException {
        try(var q=c.prepareStatement("SELECT id FROM funcionario WHERE id=? FOR UPDATE")) { q.setLong(1,funcionarioId); try(var r=q.executeQuery()) { if(!r.next()) throw new IllegalArgumentException("Funcionário não encontrado."); } }
    }
    private static void validarSemSobreposicao(Connection c,ParametroRemuneratorio p) throws SQLException {
        String sql="SELECT id FROM parametro_remuneratorio WHERE funcionario_id=? AND (? IS NULL OR vigente_desde<=?) AND (vigente_ate IS NULL OR vigente_ate>=?) FOR UPDATE";
        try(var q=c.prepareStatement(sql)) {
            q.setLong(1,p.funcionarioId());
            if(p.vigenteAte()==null) { q.setNull(2,java.sql.Types.DATE); q.setNull(3,java.sql.Types.DATE); }
            else { q.setDate(2,Date.valueOf(p.vigenteAte())); q.setDate(3,Date.valueOf(p.vigenteAte())); }
            q.setDate(4,Date.valueOf(p.vigenteDesde()));
            try(var r=q.executeQuery()) { if(r.next()) throw new IllegalArgumentException("Vigência de parâmetro remuneratório sobreposta."); }
        }
    }
    private static Optional<ParametroRemuneratorio> parametroVigente(Connection c,long funcionarioId,CompetenciaFolha competencia) throws SQLException {
        LocalDate ref=competencia.valor().atDay(1);
        try(var q=c.prepareStatement("SELECT * FROM parametro_remuneratorio WHERE funcionario_id=? AND vigente_desde<=? AND (vigente_ate IS NULL OR vigente_ate>=?) ORDER BY id FOR UPDATE")) {
            q.setLong(1,funcionarioId); q.setDate(2,Date.valueOf(ref)); q.setDate(3,Date.valueOf(ref));
            try(var r=q.executeQuery()) { if(!r.next()) return Optional.empty(); var primeiro=parametro(r); if(r.next()) throw new IllegalStateException("Mais de um parâmetro remuneratório vigente para o funcionário."); return Optional.of(primeiro); }
        }
    }
    private static List<RubricaRemuneratoria> rubricasVigentes(Connection c,long funcionarioId,CompetenciaFolha competencia) throws SQLException {
        LocalDate ref=competencia.valor().atDay(1); var itens=new ArrayList<RubricaRemuneratoria>();
        try(var q=c.prepareStatement("SELECT * FROM rubrica_remuneratoria WHERE funcionario_id=? AND vigente_desde<=? AND (vigente_ate IS NULL OR vigente_ate>=?) ORDER BY id FOR UPDATE")) {
            q.setLong(1,funcionarioId); q.setDate(2,Date.valueOf(ref)); q.setDate(3,Date.valueOf(ref));
            try(var r=q.executeQuery()) { while(r.next()) itens.add(rubrica(r)); }
        }
        return List.copyOf(itens);
    }
    private static ParametroRemuneratorio parametroPorOperacao(Connection c,String op) throws SQLException {
        try(var q=c.prepareStatement("SELECT * FROM parametro_remuneratorio WHERE operacao_id=?")) { q.setString(1,op); try(var r=q.executeQuery()) { return r.next()?parametro(r):null; } }
    }
    private static RubricaRemuneratoria rubricaPorOperacao(Connection c,String op) throws SQLException {
        try(var q=c.prepareStatement("SELECT * FROM rubrica_remuneratoria WHERE operacao_id=?")) { q.setString(1,op); try(var r=q.executeQuery()) { return r.next()?rubrica(r):null; } }
    }
    private static boolean mesmoParametro(ParametroRemuneratorio a,ParametroRemuneratorio b) {
        return a.funcionarioId()==b.funcionarioId() && a.salarioBase().compareTo(b.salarioBase())==0
                && a.vigenteDesde().equals(b.vigenteDesde()) && Objects.equals(a.vigenteAte(),b.vigenteAte())
                && a.origem().equals(b.origem()) && a.autorId()==b.autorId();
    }
    private static boolean mesmaRubrica(RubricaRemuneratoria a,RubricaRemuneratoria b) {
        return a.funcionarioId()==b.funcionarioId() && a.tipo()==b.tipo() && a.codigo().equals(b.codigo())
                && a.descricao().equals(b.descricao()) && a.valor().compareTo(b.valor())==0
                && a.vigenteDesde().equals(b.vigenteDesde()) && Objects.equals(a.vigenteAte(),b.vigenteAte())
                && a.origem().equals(b.origem()) && a.autorId()==b.autorId();
    }
    private static <T> T conflitoOperacao() { throw new IllegalStateException("Operação de folha reutilizada com ação ou dados diferentes."); }

    private static void inserirResultado(Connection c,long calculoId,ResultadoFolhaFuncionario item) throws SQLException {
        long resultadoId;
        String sql="INSERT INTO resultado_folha_funcionario(calculo_id,funcionario_id,pessoa_id,elegivel,motivo_exclusao,parametro_id,parametro_origem,parametro_vigente_desde,parametro_vigente_ate,salario_base,total_acrescimos,total_descontos,bruto,liquido) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try(var q=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            q.setLong(1,calculoId); q.setLong(2,item.funcionarioId()); q.setLong(3,item.pessoaId()); q.setBoolean(4,item.elegivel()); q.setString(5,item.motivoExclusao());
            if(item.parametroId()==null) q.setNull(6,java.sql.Types.BIGINT); else q.setLong(6,item.parametroId());
            q.setString(7,item.origemParametro()); dataNula(q,8,item.vigenteDesdeParametro()); dataNula(q,9,item.vigenteAteParametro());
            q.setBigDecimal(10,item.salarioBase()); q.setBigDecimal(11,item.totalAcrescimos()); q.setBigDecimal(12,item.totalDescontos()); q.setBigDecimal(13,item.bruto()); q.setBigDecimal(14,item.liquido()); q.executeUpdate();
            try(var k=q.getGeneratedKeys()) { if(!k.next()) throw new SQLException("ID do resultado ausente."); resultadoId=k.getLong(1); }
        }
        for(var r:item.rubricas()) try(var q=c.prepareStatement("INSERT INTO resultado_folha_rubrica(resultado_id,rubrica_id,tipo,codigo,descricao,valor,origem,vigente_desde,vigente_ate) VALUES(?,?,?,?,?,?,?,?,?)")) {
            q.setLong(1,resultadoId); q.setLong(2,r.id()); q.setString(3,r.tipo().name()); q.setString(4,r.codigo()); q.setString(5,r.descricao()); q.setBigDecimal(6,r.valor()); q.setString(7,r.origem()); q.setDate(8,Date.valueOf(r.vigenteDesde())); dataNula(q,9,r.vigenteAte()); q.executeUpdate();
        }
    }

    private static CalculoFolha carregarCalculo(Connection c,long id) throws SQLException {
        try(var q=c.prepareStatement("SELECT * FROM calculo_folha WHERE id=?")) {
            q.setLong(1,id); try(var r=q.executeQuery()) {
                if(!r.next()) return null;
                LocalDate comp=r.getDate("competencia").toLocalDate(); var competencia=new CompetenciaFolha(java.time.YearMonth.from(comp));
                var itens=new ArrayList<ResultadoFolhaFuncionario>();
                try(var qi=c.prepareStatement("SELECT * FROM resultado_folha_funcionario WHERE calculo_id=? ORDER BY funcionario_id")) {
                    qi.setLong(1,id); try(var ri=qi.executeQuery()) { while(ri.next()) itens.add(carregarResultado(c,ri)); }
                }
                return new CalculoFolha(r.getLong("id"),competencia,r.getInt("versao"),r.getBoolean("ativo"),r.getLong("autor_id"),r.getTimestamp("instante_utc").toInstant(),r.getString("origem"),r.getString("operacao_id"),itens,r.getBigDecimal("total_bruto"),r.getBigDecimal("total_descontos"),r.getBigDecimal("total_liquido"));
            }
        }
    }

    private static ResultadoFolhaFuncionario carregarResultado(Connection c,ResultSet r) throws SQLException {
        long itemId=r.getLong("id"); var rubricas=new ArrayList<ResultadoFolhaFuncionario.RubricaCalculada>();
        try(var q=c.prepareStatement("SELECT * FROM resultado_folha_rubrica WHERE resultado_id=? ORDER BY id")) {
            q.setLong(1,itemId); try(var rr=q.executeQuery()) { while(rr.next()) rubricas.add(new ResultadoFolhaFuncionario.RubricaCalculada(rr.getLong("rubrica_id"),rr.getString("codigo"),rr.getString("descricao"),RubricaRemuneratoria.TipoRubrica.valueOf(rr.getString("tipo")),rr.getBigDecimal("valor"),rr.getString("origem"),rr.getDate("vigente_desde").toLocalDate(),dataLocal(rr,"vigente_ate"))); }
        }
        long parametro=r.getLong("parametro_id"); Long parametroId=r.wasNull()?null:parametro;
        return new ResultadoFolhaFuncionario(r.getLong("funcionario_id"),r.getLong("pessoa_id"),r.getBoolean("elegivel"),r.getString("motivo_exclusao"),r.getBigDecimal("salario_base"),parametroId,r.getString("parametro_origem"),dataLocal(r,"parametro_vigente_desde"),dataLocal(r,"parametro_vigente_ate"),rubricas,r.getBigDecimal("total_acrescimos"),r.getBigDecimal("total_descontos"),r.getBigDecimal("bruto"),r.getBigDecimal("liquido"));
    }

    private static ParametroRemuneratorio parametro(ResultSet r) throws SQLException { return new ParametroRemuneratorio(r.getLong("id"),r.getLong("funcionario_id"),r.getBigDecimal("salario_base"),r.getDate("vigente_desde").toLocalDate(),dataLocal(r,"vigente_ate"),r.getString("origem"),r.getLong("autor_id"),r.getTimestamp("instante_utc").toInstant(),r.getString("operacao_id")); }
    private static RubricaRemuneratoria rubrica(ResultSet r) throws SQLException { return new RubricaRemuneratoria(r.getLong("id"),r.getLong("funcionario_id"),RubricaRemuneratoria.TipoRubrica.valueOf(r.getString("tipo")),r.getString("codigo"),r.getString("descricao"),r.getBigDecimal("valor"),r.getDate("vigente_desde").toLocalDate(),dataLocal(r,"vigente_ate"),r.getString("origem"),r.getLong("autor_id"),r.getTimestamp("instante_utc").toInstant(),r.getString("operacao_id")); }
    private static ParametroRemuneratorio comId(ParametroRemuneratorio p,long id) { return new ParametroRemuneratorio(id,p.funcionarioId(),p.salarioBase(),p.vigenteDesde(),p.vigenteAte(),p.origem(),p.autorId(),p.instanteUtc(),p.operacaoId()); }
    private static RubricaRemuneratoria comId(RubricaRemuneratoria r,long id) { return new RubricaRemuneratoria(id,r.funcionarioId(),r.tipo(),r.codigo(),r.descricao(),r.valor(),r.vigenteDesde(),r.vigenteAte(),r.origem(),r.autorId(),r.instanteUtc(),r.operacaoId()); }
    private static void inserirOperacao(Connection c,String op,String acao,LocalDate comp,Long funcionario,Long entidade,long autor,Instant instante,String origem) throws SQLException {
        try(var q=c.prepareStatement("INSERT INTO operacao_folha(operacao_id,acao,competencia,funcionario_id,entidade_id,autor_id,instante_utc,origem) VALUES(?,?,?,?,?,?,?,?)")) {
            q.setString(1,op); q.setString(2,acao); dataNula(q,3,comp); if(funcionario==null) q.setNull(4,java.sql.Types.BIGINT); else q.setLong(4,funcionario); if(entidade==null) q.setNull(5,java.sql.Types.BIGINT); else q.setLong(5,entidade); q.setLong(6,autor); q.setTimestamp(7,Timestamp.from(instante)); q.setString(8,origem); q.executeUpdate();
        }
    }
    private static Operacao operacao(Connection c,String op) throws SQLException {
        try(var q=c.prepareStatement("SELECT acao,competencia,funcionario_id,autor_id,origem,instante_utc,entidade_id FROM operacao_folha WHERE operacao_id=?")) { q.setString(1,op); try(var r=q.executeQuery()) { if(!r.next()) return null; Date d=r.getDate("competencia"); long funcionario=r.getLong("funcionario_id"); Long funcionarioId=r.wasNull()?null:funcionario; return new Operacao(r.getString("acao"),d==null?null:d.toLocalDate(),funcionarioId,r.getLong("autor_id"),r.getString("origem"),r.getTimestamp("instante_utc").toInstant(),r.getLong("entidade_id")); } }
    }
    private static void dataNula(java.sql.PreparedStatement q,int i,LocalDate d) throws SQLException { if(d==null) q.setNull(i,java.sql.Types.DATE); else q.setDate(i,Date.valueOf(d)); }
    private static LocalDate dataLocal(ResultSet r,String coluna) throws SQLException { Date d=r.getDate(coluna); return d==null?null:d.toLocalDate(); }
    private static RuntimeException falha(SQLException e) { if(e.getErrorCode()==1062) return new ChaveUnicaException(e); if(e.getErrorCode()==1452) return new IllegalArgumentException("Funcionário ou rubrica referenciada não encontrado.",e); return new IllegalStateException("Falha na persistência da folha.",e); }
    private <T> T transacao(Trabalho<T> trabalho) {
        try(var c=banco.abrir()) { c.setAutoCommit(false); try { T v=trabalho.executar(c); c.commit(); return v; } catch(SQLException|RuntimeException e) { try { c.rollback(); } catch(SQLException rollback) { e.addSuppressed(rollback); } if(e instanceof RuntimeException x) throw x; throw falha((SQLException)e); } }
        catch(SQLException e) { throw falha(e); }
    }
    @FunctionalInterface private interface Trabalho<T> { T executar(Connection c) throws SQLException; }
    private record PacoteValidado(ValidacaoFolha validacao,CalculoFolha calculo) {}
    private record Operacao(String acao,LocalDate competencia,Long funcionarioId,long autorId,String origem,Instant instanteUtc,long entidadeId) {}
    private static final class ChaveUnicaException extends IllegalStateException {
        private ChaveUnicaException(SQLException causa) { super("Violação de chave única ao registrar operação de folha.",causa); }
    }
}
