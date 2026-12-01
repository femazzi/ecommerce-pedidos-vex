# CRUD e transações na Aula 13

Registro histórico da Aula 13. O back-end atual usa os serviços e
repositórios descritos na [migração para Spring Boot](a14-migracao-spring.md).

## Políticas de exclusão

| Entidade ou relação | Política | Motivo |
| --- | --- | --- |
| Pedido aberto → ItemPedido | Exclusão física com `CASCADE` | O item pertence ao pedido. |
| Cliente → Pedido | `RESTRICT` | A associação com o cliente preserva o histórico. Um cliente sem pedidos pode ser excluído. |
| Produto → ItemPedido | `RESTRICT` no banco e exclusão lógica pelo DAO | O item conserva o vínculo e o preço praticado. O catálogo oculta produtos inativos. A equipe usa a mesma regra para produtos que ainda não foram vendidos. |
| Pedido pago e seus itens | Exclusão bloqueada pelos DAOs | O pedido pago e seu preço fazem parte do histórico de vendas. |
| Item de pedido aberto | Exclusão física | O rascunho pode ser editado antes da finalização. |

## Operações

| Entidade | Inclusão e consulta | Atualização | Exclusão |
| --- | --- | --- | --- |
| Produto | `inserir` e `buscarPorId` | Nome, descrição e preço. Estoque via `ajustarEstoque`. | Inativa o produto |
| Cliente | `inserir` e `buscarPorId` | Nome, e-mail, telefone e endereço | Exclui se estiver sem pedidos |
| Pedido | `inserir` e `buscarPorId` | Troca o cliente do pedido aberto | Exclui pedido aberto e seus itens |
| ItemPedido | `inserir`, `buscarPorId` e `listarPorPedido` | Ajusta a quantidade e mantém o preço praticado | Exclui o item de um pedido aberto |

O contrato `Repositorio<Entrada, Registro>` padroniza o CRUD dos quatro
DAOs. As classes de domínio não dependem de JDBC. A troca de SGBD exige
revisar as consultas e o DDL específicos de PostgreSQL.

`ProdutoDao.ajustarEstoque(id, estoqueEsperado, novoEstoque)` altera o saldo
somente se o produto estiver ativo e o saldo esperado ainda for o atual.
A edição de nome, descrição e preço preserva o saldo no banco.

## Finalização

`PedidoDao.finalizar(pedido)` recebe o pedido já pago no domínio. Grava um
novo pedido ou finaliza um rascunho do mesmo cliente pelo número do pedido.
Na finalização de um rascunho, os itens refletem o agregado recebido e a
chave do pedido permanece a mesma. O salvamento de rascunhos deixa o
estoque do banco disponível até a finalização.

O DAO grava o cabeçalho, grava os itens e baixa o estoque usando a mesma
`Connection`. Cada baixa exige um produto ativo e quantidade disponível no
banco. Uma falha provoca rollback do cabeçalho, dos itens e das baixas já
executadas. O DAO restaura o autocommit depois do commit ou rollback e fecha a
conexão.

## Verificação local

Para uma base criada na Aula 12, aplique a migração uma vez. Para uma base
nova, use diretamente o `schema.sql` conforme a [configuração da Aula 12](a12-persistencia-jdbc.md).

```powershell
psql -h localhost -U vex -d vex -v ON_ERROR_STOP=1 -1 -f backend/src/main/resources/migracao-a13.sql
mvn -f backend/pom.xml clean test
```

Configure as variáveis `VEX_TEST_DB_*` descritas na Aula 12 para executar
`PersistenciaJdbcIT` contra PostgreSQL. A suíte cobre CRUD, migração de
chaves estrangeiras, preço histórico, finalização e as seguintes falhas.

| Cenário | Resultado esperado |
| --- | --- |
| Segundo item sem produto cadastrado | Rascunho e itens anteriores preservados. |
| Estoque insuficiente após a primeira baixa | Pedido e itens desfeitos. Estoque dos dois produtos preservado. |
| Pedido pago enviado novamente | Pedido preservado e estoque baixado uma única vez. |
| Tentativa de excluir cliente com pedidos | Mensagem de negócio e vínculo preservado. |

## Teste cruzado

Equipe Vex. Branch `feature/crud-completo`. Número do PR e equipes
parceiras pendentes.

| Cenário para a validação entre equipes | Achado da Vex no outro sistema | Achado da outra equipe na Vex |
| --- | --- | --- |
| Atualizar com ID inválido ou inexistente | Pendente | Pendente |
| Excluir cliente com pedidos | Pendente | Pendente |
| Excluir pedido aberto com itens e tentar excluir um pedido pago | Pendente | Pendente |
| Alterar preço e conferir pedido antigo | Pendente | Pendente |
| Provocar falha de estoque durante uma finalização | Pendente | Pendente |
| Excluir produto e tentar cadastrar novamente com o mesmo código | Pendente | Pendente |

Após a troca, registrar a falha mais relevante, a correção e qualquer
política de exclusão que a equipe decida rever.

## Linha de base para a Aula 14

A camada Java de persistência JDBC tem 538 linhas não vazias, contando
conexão, contrato, exceção e DAOs. A Aula 12 tinha 257, sob o mesmo critério.
SQL e testes ficam fora dessa contagem. O padrão de abrir a conexão,
preparar o comando, vincular parâmetros e verificar o resultado se repete
nos quatro DAOs. As regras da A13 concentram-se nos filtros de atividade e
situação, nas políticas de exclusão e na baixa transacional.
