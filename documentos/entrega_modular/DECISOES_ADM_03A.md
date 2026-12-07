# Decisões de demonstração — ADM-03A

Estas regras são parâmetros aprovados para a demonstração; não são atribuídas ao PDF como requisitos originais.

- Bruto = salário base + acréscimos; líquido = bruto - descontos.
- Valores monetários são `DECIMAL(12,2)`/`BigDecimal`, arredondados em centavos com `HALF_UP`. Nenhum imposto ou alíquota não especificado é calculado.
- Elegibilidade exige funcionário ativo, vínculo diferente de `TERCEIRIZADO`, cadastro pessoal completo confirmado pela porta pública de Identidade e parâmetro remuneratório vigente.
- Para a demonstração, a vigência é avaliada no primeiro dia civil da competência (`YYYY-MM-01`).
- Inativos, terceirizados e pessoas com cadastro incompleto são registrados como excluídos, com motivo, e não entram nos totais.
- Descontos maiores que o bruto rejeitam o cálculo sem persistência parcial.
- Reprocessar cria versão histórica; uma competência mantém somente uma versão ativa. Recálculo após validação pertence ao bloqueio do próximo cartão e é recusado.
- Sem pagamento, transferência bancária, INSS, IRRF ou alíquotas não aprovadas.

## Contrato de integração — completude da Pessoa

O contrato público `ServicoIdentidade.cadastroPessoalCompleto(Sessao, long)` valida a sessão e autoriza apenas coordenador ativo ou a própria pessoa. Retorna `true` somente quando CPF, nome e e-mail estão preenchidos; telefone é opcional. Pessoa inexistente ou com campos obrigatórios ausentes retorna `false`. O adaptador da composição da aplicação delega para esse contrato pela porta `CadastroPessoalParaFolha` do Administrativo; nenhum dado pessoal é retornado ao consumidor.
