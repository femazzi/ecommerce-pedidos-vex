# Relatório de testes de integração e cobertura da Aula 11

Equipe Vex · `feature/testes-integracao`

## Fluxos verificados

| Cenário | Resultado observado |
|---|---|
| Pedido aprovado | O cliente é recuperado do cadastro por CPF. O pedido soma dois itens, o Pix emite comprovante, a situação passa a PAGO e o estoque reflete as quantidades compradas. |
| Pagamento recusado | O processador simulado recebe o total exato uma vez. A exceção identifica o pedido, o meio e o valor. O pedido fica ABERTO, com os itens e o estoque preservados. Um novo Pix aprova o mesmo pedido sem baixar estoque outra vez. |
| Pedido vazio | O pedido permanece ABERTO e o processador não é acionado. |
| Boleto pendente | O primeiro pagamento fica sem vínculo e sem comprovante. Após a compensação, o mesmo boleto é vinculado e o pedido passa a PAGO. |

Os testes integram o domínio em memória. O Mockito substitui o `ProcessadorPagamento` nos cenários de recusa e pedido vazio. A aprovação por Pix e a compensação do boleto usam as implementações do projeto.

## Execução

Com Java 17 e Maven, a partir da raiz do repositório:

```powershell
mvn -f backend/pom.xml clean test
```

O Surefire executa as classes `*IT` junto com a suíte unitária. A execução final teve **61 testes** (57 unitários e 4 de integração), com zero falhas, erros ou testes ignorados. Consulte `backend/target/surefire-reports/` e `backend/target/site/jacoco/index.html`.

## Cobertura medida

Percentual de **linhas** do JaCoCo, comparando a suíte unitária da A10 com a execução completa da A11.

| Pacote ou total | A10 | A11 |
|---|---:|---:|
| Projeto completo | 363/572 (63,5%) | 378/572 (66,1%) |
| Domínio (`modelo` e `modelo.pagamento`) | 292/327 (89,3%) | 307/327 (93,9%) |
| `modelo` | 183/209 (87,6%) | 198/209 (94,7%) |
| `modelo.pagamento` | 109/118 (92,4%) | 109/118 (92,4%) |
| `servico` | 17/19 (89,5%) | 17/19 (89,5%) |
| `excecao` | 32/32 (100%) | 32/32 (100%) |
| `util` | 22/26 (84,6%) | 22/26 (84,6%) |
| `com.vex.ecommerce` (console) | 0/168 (0%) | 0/168 (0%) |

| Classe | A10 | A11 |
|---|---:|---:|
| `Pedido` | 44/59 (74,6%) | 57/59 (96,6%) |
| `ItemPedido` | 21/25 (84,0%) | 23/25 (92,0%) |
| `Produto` | 45/48 (93,8%) | 45/48 (93,8%) |
| `Cliente` | 40/43 (93,0%) | 40/43 (93,0%) |
| `Pessoa` | 15/15 (100%) | 15/15 (100%) |
| `Funcionario` | 15/16 (93,8%) | 15/16 (93,8%) |
| `SituacaoPedido` | 3/3 (100%) | 3/3 (100%) |
| `FormaPagamento` | 21/21 (100%) | 21/21 (100%) |
| `CartaoCredito` | 27/32 (84,4%) | 27/32 (84,4%) |
| `Boleto` | 22/25 (88,0%) | 22/25 (88,0%) |
| `Pix` | 15/16 (93,8%) | 15/16 (93,8%) |
| `TipoChavePix` | 10/10 (100%) | 10/10 (100%) |
| `ValeCompras` | 14/14 (100%) | 14/14 (100%) |
| `Cadastro` | 17/19 (89,5%) | 17/19 (89,5%) |
| `PedidoUtils` | 22/26 (84,6%) | 22/26 (84,6%) |
| `CadastroDuplicadoException` | 6/6 (100%) | 6/6 (100%) |
| `ClienteNaoEncontradoException` | 4/4 (100%) | 4/4 (100%) |
| `ECommerceException` | 2/2 (100%) | 2/2 (100%) |
| `EstoqueInsuficienteException` | 8/8 (100%) | 8/8 (100%) |
| `PagamentoRecusadoException` | 8/8 (100%) | 8/8 (100%) |
| `PedidoInvalidoException` | 4/4 (100%) | 4/4 (100%) |
| `Aplicacao` e classes internas | 0/168 (0%) | 0/168 (0%) |

O domínio superou a meta de 70%. A cobertura geral ficou em 66,1% porque as 168 linhas da entrada de console também entram no denominador. A suíte Maven exercita os fluxos pelo domínio e pelo cadastro. Os comandos de demonstração do console seguem documentados no [mapa da A09](a09-mapa-de-excecoes.md).
