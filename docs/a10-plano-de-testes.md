# Plano de testes unitários da Aula 10

Equipe Vex · `feature/testes-unitarios`

## Escopo

Os testes JUnit 5 verificam as regras do domínio e do cadastro com objetos novos em cada cenário. Os valores monetários são conferidos com `BigDecimal.compareTo`, incluindo pagamentos cujo valor tem uma escala decimal diferente do total.

| Classe | Caminhos válidos | Limites e falhas |
|---|---|---|
| `Produto` | Cadastro ativo, alteração de preço e descrição, baixa até zerar o estoque | Nome vazio, preço nulo, zero ou negativo, estoque negativo ou insuficiente, baixa em produto inativo |
| `Cliente` e `Pessoa` | Identificação, normalização de CPF, atualização de contato e resumo | Nome vazio, CPF inválido e e-mail malformado |
| `Funcionario` e `Pessoa` | Identificação por matrícula, resumo e mudança de cargo | Documento, matrícula ou cargo ausente |
| `ItemPedido` | Vínculo com o produto, subtotal e preço preservado após alteração no catálogo | Produto ausente ou quantidade não positiva |
| `Pedido` | Estado inicial, inclusão e soma dos itens, aprovação por Pix | Falta de estoque, lista protegida, pedido vazio ou já pago, pagamento ausente, divergente, recusado ou reutilizado |
| `Cadastro` | Produtos com códigos distintos e busca de cliente com ou sem máscara | Duplicidade de código ou CPF e cliente não encontrado |
| `CartaoCredito` | Compra à vista, em 12 parcelas e no valor exato do limite | Limite insuficiente e número de parcelas fora da faixa |
| `Boleto` | Código e vencimento, resumo e compensação | Vencimento passado e pagamento pendente |
| `Pix` e `FormaPagamento` | Normalização da chave, confirmação com valor equivalente e preservação da primeira efetivação | Chave inválida, tipo ausente, valor nulo e alteração após efetivação |
| `ValeCompras` | Débito parcial, uso do saldo integral e repetição sem novo débito | Saldo inicial negativo ou insuficiente |
| `PedidoUtils` | Número de pedido, subtotal, faixas de frete e teto de desconto | Limiares de frete grátis e desconto máximo |

## Execução e cobertura

Na raiz do repositório, com Java 17 e Maven:

```powershell
mvn -f backend/pom.xml clean test
```

Na A09, o Maven não descobria testes automatizados. Na A10, foram executados **57 testes**, com zero falhas, erros ou testes ignorados. O JaCoCo registrou **89,3% de cobertura de linhas no domínio** (`modelo` e `modelo.pagamento`, 292 de 327 linhas). A meta de 70% foi atingida. A cobertura geral foi de 63,5% (363 de 572 linhas), incluindo a aplicação de console.

| Classe | Linhas cobertas | Cobertura |
|---|---:|---:|
| `Produto` | 45/48 | 93,8% |
| `Cliente` | 40/43 | 93,0% |
| `Pessoa` | 15/15 | 100% |
| `Funcionario` | 15/16 | 93,8% |
| `Pedido` | 44/59 | 74,6% |
| `ItemPedido` | 21/25 | 84,0% |
| `SituacaoPedido` | 3/3 | 100% |
| `FormaPagamento` | 21/21 | 100% |
| `CartaoCredito` | 27/32 | 84,4% |
| `Boleto` | 22/25 | 88,0% |
| `Pix` | 15/16 | 93,8% |
| `TipoChavePix` | 10/10 | 100% |
| `ValeCompras` | 14/14 | 100% |
| `Cadastro` | 17/19 | 89,5% |
| `PedidoUtils` | 22/26 | 84,6% |

Resultados por teste em `backend/target/surefire-reports/`. Relatório navegável de cobertura em `backend/target/site/jacoco/index.html`.
