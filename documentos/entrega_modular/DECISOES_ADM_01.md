# Decisões de demonstração — ADM-01

Registradas para a implementação de ADM-01; são parâmetros aprovados para a demonstração e **não são atribuídos ao PDF como requisitos originais**.

- Coordenador com conta ativa pode gerenciar funcionários, setores, centros de custo e o catálogo de recursos.
- Pessoa com conta ativa pode consultar somente o próprio vínculo funcional. A autorização compara o `pessoaId` validado da sessão ao `pessoaId` do funcionário.
- Identidade, Pessoa, conta e sessão permanecem no Acadêmico. O Administrativo não cria cópias nem acessa tabelas de identidade.
- Cada centro de custo referencia exatamente um setor.
- ADM-01 cataloga recursos por código, nome, categoria e situação. Alçadas, limites, autorização e distribuição são escopo de ADM-02.
- IDs de pessoa são opacos, sem FK do Administrativo para Identidade.
