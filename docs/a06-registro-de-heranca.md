# Registro de decisão de herança da Aula 06

Equipe Vex · Sistema de Gestão de Pedidos · `feature/heranca-complementos`

## Onde usamos herança

| Classe base | Especializações | Justificativa |
|---|---|---|
| `Pessoa` | `Cliente`, `Funcionario` | As duas especializações compartilham nome, documento e a construção do resumo. Cada uma define sua identificação. |
| `FormaPagamento` | `CartaoCredito`, `Boleto`, `Pix` | As três compartilham valor, data de efetivação e resumo. Cada uma controla suas próprias validações e processamento. |

O [diagrama editável](a06-hierarquias.drawio) e a [visualização em PNG](a06-hierarquias.png) registram as generalizações com triângulos vazados.

## Onde escolhemos composição

A proposta de fazer `CarrinhoDeCompras` estender `ArrayList<ItemPedido>` exporia operações como `clear()` e permitiria que o chamador ignorasse as regras do carrinho. Um carrinho representa uma compra em formação e contém itens. Quando a funcionalidade for criada, a lista ficará privada e será alterada pelos métodos de negócio. A coleção de `Pedido` já demonstra esse encapsulamento com uma visualização somente para leitura.

## Regras verificadas

- Cartão aceita até 12 parcelas e boleto rejeita vencimento anterior à data atual.
- Pix exige tipo e chave compatíveis. O modelo didático valida o formato: CPF e CNPJ numéricos sem máscara, e-mail com domínio, telefone com prefixo internacional e chave aleatória no formato UUID.
- Pagamentos começam com data ausente. A primeira efetivação registra a hora do sistema e processamentos seguintes preservam essa data.
- O exemplo existente em `Aplicacao` percorre as formas de pagamento pelo tipo comum.

## Checklist da equipe

- [x] Classes abstratas, especializações, sobrescritas e chamada a `super` verificadas no código.
- [x] Regras de cartão, boleto e Pix verificadas.
- [x] Diagrama editável e imagem versionados, com decisão de composição registrada.
- [ ] Revisão por colega e feedback registrados após a revisão do PR.
