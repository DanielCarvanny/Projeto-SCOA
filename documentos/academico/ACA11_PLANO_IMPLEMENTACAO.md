# ACA-11 — Solicitações e documentos acadêmicos

Responsável acadêmico: Dan. Referência: ACA-17. Base: fluxos de consulta do ACA-09.

## Recorte inicial

- Usar o login institucional para vincular cada solicitação à pessoa e ao vínculo acadêmico do aluno.
- Registrar protocolo, tipo solicitado, situação, instante e autor de cada operação. Uma tentativa repetida com a mesma chave deve recuperar o protocolo anterior.
- Separar a solicitação de emissão do envio de documentos do ACA-05.
- Consultar os dados acadêmicos pelas interfaces da aplicação. Cada tipo de documento deve ter critérios explícitos de emissão e campos obrigatórios antes de gerar o arquivo.
- Impedir a emissão quando dados obrigatórios estiverem ausentes ou a fonte oficial estiver indisponível. Manter a solicitação consultável para acompanhamento.

## Sequência de implementação

1. Confirmar os tipos previstos no requisito ACA-17, seus campos e quem pode emitir cada tipo.
2. Criar protocolo, regras de transição e persistência com autoria e proteção contra repetição.
3. Conectar as consultas do ACA-09 e implementar as verificações por tipo.
4. Ligar solicitação, acompanhamento e emissão autorizada ao menu institucional.
5. Validar titularidade, rastreabilidade, recusa por dados incompletos e emissão com dados completos.

Estado: análise inicial. Os tipos e requisitos de emissão serão confirmados na especificação antes de codificar a emissão.