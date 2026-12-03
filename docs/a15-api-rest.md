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

O banco usa as situações `ABERTO` e `PAGO`. O React exibe `ABERTO` como
`PENDENTE`. Os produtos têm categoria e devolvem `precoExato` como
texto decimal, além de `preco` numérico. O CEP do cliente é normalizado
para oito dígitos. Clientes antigos podem ter CEP nulo. A edição de
produto aceita `estoqueEsperado` e `estoque` juntos para atualizar o saldo
e os demais dados na mesma transação. O histórico de entrega faz parte da
integração do checkout.

| Código | Quando ocorre |
| --- | --- |
| `400` | Corpo ausente, JSON inválido, valor fora das regras ou rota com parâmetro inválido. |
| `404` | Produto ativo, cliente, pedido ou item inexistente. |
| `409` | Duplicidade, estoque insuficiente ou desatualizado, pagamento recusado ou operação incompatível com o estado do recurso. |
| `500` | Falha interna com mensagem pública genérica. |

O erro tem `status`, `erro`, `mensagem`, `caminho`, `instante` em UTC e `campos` quando há erros de validação de formulário.

## Executar e conferir

1. Em um PostgreSQL novo, aplique `backend/src/main/resources/schema.sql`. Em um banco existente, aplique os scripts pendentes na ordem `migracao-a15.sql` e `migracao-integracao-cadastros.sql`. Produtos antigos recebem a categoria **Sem categoria**.
2. Configure `VEX_DB_URL`, `VEX_DB_USUARIO` e `VEX_DB_SENHA` conforme o [guia da Aula 14](a14-migracao-spring.md). Em `backend`, execute `mvn spring-boot:run`.
3. Importe a [coleção Postman](Vex-A15.postman_collection.json). Execute as pastas em ordem no Collection Runner. A coleção gera identificadores de teste e verifica os códigos HTTP. Use um banco de demonstração.
4. Nos testes Java, configure `VEX_TEST_DB_URL`, `VEX_TEST_DB_USUARIO` e `VEX_TEST_DB_SENHA` e execute `mvn -B verify`. O teste HTTP com PostgreSQL verifica a precisão do valor, o rollback na recusa, a baixa única do estoque e o comprovante gravado.
5. No frontend, execute `npm ci`, `npm run lint`, `npm run format:check`, `npm test`, `npm run build`, `npx playwright install chromium` e `npm run test:e2e`.

## Integração contínua

O [workflow](../.github/workflows/ci.yml) roda em pushes e pull requests. Os dois jobs verificam Java com PostgreSQL efêmero e React com Chromium. A execução de teste usa credenciais exclusivas do banco descartável do runner.

- A execução de referência passou com Java, PostgreSQL e React. [CI de referência](https://github.com/femazzi/ecommerce-pedidos-vex/actions/runs/46780384600)
- A branch `test/a15-evidencia-ci` mudou a asserção do total do carrinho em um centavo. O job de React falhou em `npm test`. [Falha controlada](https://github.com/femazzi/ecommerce-pedidos-vex/actions/runs/46780527288)
- A asserção do total foi restaurada. A repetição do pipeline também revelou que o teste de exclusão podia sair do formulário antes de a navegação da ação terminar. O teste agora aguarda o retorno à lista de produtos antes de abrir o catálogo. [Histórico da recuperação](https://github.com/femazzi/ecommerce-pedidos-vex/actions?query=branch%3Atest%2Fa15-evidencia-ci) · [Checks da Aula 15](https://github.com/femazzi/ecommerce-pedidos-vex/pull/16/checks)

Referências para a validação e os testes de navegador. [Spring MVC](https://docs.spring.io/spring-framework/reference/6.2/web/webmvc/mvc-controller/ann-validation.html) · [Playwright no CI](https://playwright.dev/docs/ci)
