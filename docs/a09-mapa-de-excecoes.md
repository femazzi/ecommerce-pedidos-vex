# Mapa de exceções da Aula 09

Equipe Vex · `feature/tratamento-excecoes`

## Critério da equipe

Falhas recuperáveis do fluxo de negócio são checked e derivam de `ECommerceException`. Quem chama pode pedir outra quantidade, escolher outro pagamento ou procurar um cadastro. Entradas inválidas usam `IllegalArgumentException`; operações diretas sobre um objeto inativo usam `IllegalStateException` quando o estado impede a operação.

As formas de pagamento preservam o contrato da A08. `processar(valor)` devolve `false` para uma operação pendente ou recusada. `Pedido.pagar` transforma esse resultado em `PagamentoRecusadoException` com o contexto do pedido e mantém o pedido ABERTO. A aplicação de console informa como corrigir a falha ou tentar novamente.

## Mapa de tratamento

| Fluxo | Cenário | Resultado esperado | Onde tratar |
|---|---|---|---|
| Cadastro | Nome vazio, preço nulo, zero ou negativo, estoque negativo | `IllegalArgumentException`; produto inválido não é criado | Entrada do cadastro |
| Cadastro | Nome vazio, e-mail malformado, CPF inválido | `IllegalArgumentException`; cliente inválido não é criado | Entrada do cadastro |
| Cadastro | Código de produto ou CPF repetido | `CadastroDuplicadoException`; registro original preservado | Entrada do cadastro |
| Cadastro | CPF válido sem cadastro | `ClienteNaoEncontradoException` com o identificador consultado | Entrada da consulta |
| Pedido | Produto nulo, quantidade zero ou negativa | `IllegalArgumentException`; nenhum item é inserido | Entrada do pedido |
| Pedido | Solicitação maior que o estoque disponível | `EstoqueInsuficienteException` com código, quantidade solicitada e disponibilidade | Entrada do pedido |
| Pedido | Pagar pedido vazio, alterar ou pagar pedido já pago | `PedidoInvalidoException` com número do pedido | Entrada do pedido |
| Pagamento | Processador nulo, valor divergente ou mais de 12 parcelas | `IllegalArgumentException`; pedido sem alteração | Entrada do pagamento |
| Pagamento | Limite do cartão insuficiente ou boleto ainda pendente | `PagamentoRecusadoException`; pedido ABERTO, sem comprovante | Entrada do pagamento |
| Pagamento | Reutilizar forma de pagamento efetivada | `PedidoInvalidoException`; segundo pedido ABERTO | Entrada do pagamento |
| Fluxo completo | Cadastro, pedido e Pix válidos | Pedido PAGO e comprovante disponível | Fluxo de console |

## Registro de execução

Com Java 17 ou superior e Maven, execute a partir da raiz do repositório:

```powershell
mvn -f backend/pom.xml compile
java -cp backend/target/classes com.vex.ecommerce.Aplicacao --verificar-a07
java -cp backend/target/classes com.vex.ecommerce.Aplicacao --verificar-a08
java -cp backend/target/classes com.vex.ecommerce.Aplicacao --verificar-a09
```

As demonstrações passaram com **17**, **14** e **19** verificações, respectivamente, após compilação com `javac --release 17`.

- **Cadastro:** entradas inválidas foram recusadas. Códigos de produto e CPFs repetidos foram detectados, inclusive com CPF mascarado em apenas uma das entradas. Uma consulta sem registro retornou a exceção esperada.
- **Pedido:** a tentativa de adicionar 50 unidades informou as 3 disponíveis e preservou a lista e o estoque. Pedido vazio e alterações após pagamento foram recusados.
- **Pagamento:** cartão com limite insuficiente e boleto pendente mantiveram o pedido ABERTO, sem comprovante. O Pix aprovou o pedido válido. A segunda tentativa preservou o primeiro vínculo e o estoque.

## Revisão cruzada

Pendente de execução por outra equipe. Os achados serão registrados quando a revisão ocorrer.
