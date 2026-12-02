# A15 · API REST e integração contínua

A aplicação Spring Boot expõe a API em `http://localhost:8080/api`. Envie JSON com `Content-Type: application/json`. Os identificadores nas rotas são inteiros positivos.

| Rota | Operações |
| --- | --- |
| `/produtos` | GET lista os ativos. POST cadastra com código, nome, descrição, preço e estoque. |
| `/produtos/{id}` | GET consulta. PUT edita nome, descrição e preço. DELETE inativa. |
| `/produtos/{id}/estoque` | PUT ajusta o saldo com `estoqueEsperado` e `estoque`. |
| `/clientes` | GET lista. POST cadastra com nome, CPF, e-mail, telefone e endereço. |
| `/clientes/{id}` | GET consulta. PUT edita os dados de contato e o nome. DELETE exclui cliente sem pedidos. |
| `/pedidos` | GET lista. POST cria pedido aberto com `numero` e `clienteId`. |
| `/pedidos/{id}` | GET detalha. PUT altera o cliente do pedido aberto. DELETE exclui pedido aberto. |
| `/pedidos/{id}/itens` | GET lista os itens. POST adiciona com `produtoId` e `quantidade`. |
| `/pedidos/{id}/itens/{itemId}` | GET consulta. PUT troca a quantidade. DELETE remove. |
| `/pedidos/{id}/pagamentos` | POST simula o pagamento e devolve o pedido atualizado. |

GET e PUT devolvem `200`. O cadastro devolve `201` com a localização do recurso no cabeçalho `Location`. DELETE devolve `204`.

Código de produto, CPF e número de pedido ficam fixos após o cadastro. Valores monetários são números decimais em JSON e `BigDecimal` no Java. Cada item preserva o preço de quando entrou no pedido. O pagamento calcula o total no servidor, confere o estoque e confirma tudo em uma transação. O cliente escolhe o método (`PIX`, `CARTAO_CREDITO`, `BOLETO` ou `VALE_COMPRAS`) e o resultado didático (`APROVADO` ou `RECUSADO`).

O banco usa as situações `ABERTO` e `PAGO`. O adaptador React deverá mapear `ABERTO` para `PENDENTE`. Categoria, CEP, histórico de entrega e demais dados do checkout simulado terão persistência definida na integração do frontend.

| Código | Quando ocorre |
| --- | --- |
| `400` | Corpo ausente, JSON inválido, valor fora das regras ou rota com parâmetro inválido. |
| `404` | Produto ativo, cliente, pedido ou item inexistente. |
| `409` | Duplicidade, estoque insuficiente ou desatualizado, pagamento recusado ou operação incompatível com o estado do recurso. |
| `500` | Falha interna com mensagem pública genérica. |

O erro tem `status`, `erro`, `mensagem`, `caminho`, `instante` em UTC e `campos` quando há erros de validação de formulário.
