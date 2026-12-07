# Dados sintéticos do Financeiro

Arquivo: `src/test/resources/db/financeiro/dados_demonstracao.sql`.

O seed cria um contrato fixo, uma mensalidade e um recebimento parcial fictícios no banco descartável `scoa_test`. A pessoa 900001, o usuário 7 e os valores são identificadores de teste; não representam registros nem tarifas institucionais. O critério do contrato e a competência no ano 2099 identificam os dados como demonstração. O saldo final da cobrança fica em 65,00.

O script não cria nem altera registros de identidade ou de outros módulos. Aplica-se depois das migrações financeiras e pode ser reexecutado sem duplicar contrato, cobrança, pagamento ou auditoria. A suíte financeira limpa as tabelas antes dos testes; reaplique o seed depois de executar os testes.

## Aplicar no PowerShell

Na raiz do projeto, com Docker e `.env.test` configurado:

```powershell
docker compose --env-file .env.test -f compose.test.yaml up -d --wait
Get-Content -Raw -LiteralPath .\src\test\resources\db\financeiro\dados_demonstracao.sql | docker compose --env-file .env.test -f compose.test.yaml exec -T mysql-testes sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql --default-character-set=utf8mb4 -u"$MYSQL_USER" "$MYSQL_DATABASE"'
```

O seed usa `USE scoa_test` e não deve ser executado em banco de desenvolvimento ou produção.
