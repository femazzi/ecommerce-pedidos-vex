# Persistência JDBC na Aula 12

Registro histórico da Aula 12. Para executar a versão atual, consulte a
[migração para Spring Boot](a14-migracao-spring.md).

O back-end usa PostgreSQL. O [schema SQL](../backend/src/main/resources/schema.sql) cria as tabelas `produtos`, `clientes`, `pedidos` e `itens_pedido`. O banco gera as chaves primárias e aplica unicidade ao código do produto, ao CPF e ao número do pedido. Os valores monetários em `DECIMAL` preservam o preço original com `BigDecimal`, inclusive em itens comprados antes de uma mudança no catálogo.

## Configurar um banco de desenvolvimento

Crie um banco PostgreSQL vazio e execute o schema uma vez, na raiz do repositório.

```powershell
psql -h localhost -U vex -d vex -v ON_ERROR_STOP=1 -1 -f backend/src/main/resources/schema.sql
$env:VEX_DB_URL = 'jdbc:postgresql://localhost:5432/vex'
$env:VEX_DB_USUARIO = 'vex'
$env:VEX_DB_SENHA = '<senha local>'
```

`ConexaoJdbc.doAmbiente()` lê essas variáveis. Os DAOs recebem a conexão por construtor. `ProdutoDao`, `ClienteDao` e `PedidoDao` devolvem a chave gerada na inclusão e usam `Optional` na busca por ID. `ItemPedidoDao.listarPorPedido` consulta os itens na ordem de inclusão.

Grave o cliente e os produtos antes do pedido. O `PedidoDao` persiste o pedido e os itens na mesma transação. As leituras de pedido e item devolvem registros com os dados gravados, sem executar as operações de compra novamente. A atualização do estoque no banco e a finalização transacional da compra são da A13.

## Reproduzir a prova de persistência

Use um banco PostgreSQL de teste. A conta deve poder criar um schema temporário, removido ao fim do teste. Evite colocar `currentSchema` na URL de teste.

```powershell
$env:VEX_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/vex_teste'
$env:VEX_TEST_DB_USUARIO = 'vex'
$env:VEX_TEST_DB_SENHA = '<senha local de teste>'
mvn -f backend/pom.xml clean test
```

`PersistenciaJdbcIT` aplica o schema, grava as quatro entidades, recupera os registros com novas conexões e confere chaves geradas, vínculos, estoque salvo, data e preço praticado. Também verifica consulta sem resultado e rejeição de código duplicado.

A execução com Java 17 e PostgreSQL 17 concluiu **62 testes**, com zero falhas, erros ou testes ignorados. Sem `VEX_TEST_DB_URL`, a suíte roda os 61 testes anteriores e ignora apenas o cenário com PostgreSQL.
