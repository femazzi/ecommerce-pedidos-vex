# Modelo de domínio da Aula 07

Equipe Vex · Sistema de Gestão de Pedidos · `feature/relacionamentos`

[Diagrama editável](a07-modelo-de-dominio.drawio) · [Diagrama em PNG](a07-modelo-de-dominio.png)

## Relações e regras

| Origem | Destino | Relação e multiplicidade | Regra no código |
|---|---|---|---|
| Pedido | Cliente | Associação. Cada pedido tem 1 cliente. Um cliente pode ter 0..* pedidos. | O construtor rejeita cliente nulo. |
| Pedido | ItemPedido | Composição. Cada item pertence a 1 pedido. Um pedido válido para pagamento tem 1..* itens. | `adicionarItem(Produto, int)` cria o item, valida estoque e mantém a lista protegida. Um pedido em montagem pode começar vazio. |
| ItemPedido | Produto | Associação. Cada item referencia 1 produto. Um produto pode aparecer em 0..* itens. | Produto obrigatório, quantidade positiva e preço praticado capturado no momento da inclusão. |
| Pedido | FormaPagamento | Associação 0..1 nas duas pontas. | O pedido começa sem pagamento. `pagarCom` só vincula a forma após aprovação. Pagamento repetido, reutilização de pagamento efetivado e alterações de itens após pagamento são recusados. |

As setas indicam quem mantém a referência. O diagrama inclui as hierarquias da A06. O pagamento é criado fora do pedido e associado após a aprovação. A A07 não introduz um cadastro global de pagamentos nem navegação inversa.

## Produto repetido

Cada inclusão gera uma linha própria. Isso preserva o preço praticado em cada inclusão se o preço de catálogo mudar. O recibo pode ter mais de uma linha para o mesmo produto. O estoque é baixado em cada inclusão e o total soma os subtotais com `BigDecimal`.

## Como conferir

Com Java 17 ou superior e Maven, na raiz do repositório:

```powershell
mvn -f backend/pom.xml compile
java -cp backend/target/classes com.vex.ecommerce.Aplicacao --verificar-a07
```

A verificação deve listar `OK` para:

- Pedido sem cliente, produto nulo e quantidade zero ou negativa.
- Estoque insuficiente, pagamento de pedido vazio e preservação do estado nas falhas.
- Coleção de itens protegida e duas linhas com preços praticados de R$ 100,00 e R$ 120,00, total de R$ 340,00 e estoque final de uma unidade.
- Pagamento nulo, valor divergente, recusa sem vínculo, aprovação com vínculo, segundo pagamento, alteração de pedido pago e tentativa de reutilizar um pagamento em outro pedido.

## Revisão entre equipes

O feedback externo será registrado após a revisão. Ficam previstos um ponto forte com justificativa, uma relação a questionar e uma mudança de requisito que impactaria o modelo.
