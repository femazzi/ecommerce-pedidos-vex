# Testes funcionais de pagamento da Aula 08

Equipe Vex · `feature/pagamento-polimorfico`

## Contrato e decisões

`Pedido.pagar(ProcessadorPagamento)` encaminha o total em `BigDecimal` ao processador. A situação passa de ABERTO a PAGO somente quando `processar(valor)` retorna `true`. O processador emite comprovante apenas ao efetivar. Pedido já pago e reutilização de comprovante são recusados.

| Situação | Resposta |
|---|---|
| Boleto aguardando compensação, cartão sem limite ou vale-compras sem saldo | `false`; o pedido segue aberto |
| Processador nulo, total divergente ou mais de 12 parcelas | `IllegalArgumentException` |
| Pedido vazio ou já pago | `IllegalStateException` nesta etapa |

`adicionarItem(produto)` delega a `adicionarItem(produto, 1)`. O lugar que escolhe as formas de pagamento é a aplicação. O pedido usa somente o contrato, sem ramificar por tipo. A inclusão de `ValeCompras` exigiu **zero alterações em arquivos existentes do domínio**. Somente a demonstração foi atualizada para incluir o quarto caso no laço.

## Registro dos cenários

| Cenário | Resultado esperado e observado na A08 |
|---|---|
| Pix válido | Aprovação, pedido PAGO e comprovante |
| Boleto aguardando compensação | Pedido ABERTO e comprovante ausente |
| Boleto compensado antes do vencimento | Aprovação |
| Cartão em três parcelas | Aprovação e comprovante com a bandeira |
| Cartão em 15 parcelas | Argumento recusado |
| Vale-compras | Aprovação com saldo suficiente, débito único e recusa com saldo insuficiente |
| Pedido vazio, processador nulo ou pedido já pago | Exceção do cenário correspondente |
| Laço com quatro processadores | Mesmo fluxo para todas as formas e o resultado esperado para cada uma |

Na branch da aula, execute:

```powershell
mvn -f backend/pom.xml compile
java -cp backend/target/classes com.vex.ecommerce.Aplicacao --verificar-a08
```

Checklist técnico conferido pela demonstração e pelo código. A revisão do PR será registrada quando ocorrer.
