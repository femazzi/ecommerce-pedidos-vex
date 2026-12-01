# Registro da migração para Spring Boot

Equipe Vex · `feature/migracao-spring` · Java 17 · Spring Boot 3.5.16 · PostgreSQL 17.
O número do PR será preenchido quando a branch for publicada.

O Spring Initializr gerou a referência Maven na linha 4. O POM da Vex
mantém a linha 3.5.16 exigida pelo roteiro, com os starters Web, Data JPA
e Test, o driver PostgreSQL, o Surefire e o JaCoCo.

## Iniciar e testar

Use Java 17, Maven e um banco PostgreSQL. Em um banco vazio, aplique
`schema.sql` uma vez. Em um banco da Aula 13, o schema já está preparado.
Para uma base que ainda está na Aula 12, aplique primeiro a
[migração da Aula 13](a13-crud-transacional.md#verificação-local).

```powershell
psql -h localhost -U vex -d vex -v ON_ERROR_STOP=1 -1 -f backend/src/main/resources/schema.sql
$env:VEX_DB_URL = 'jdbc:postgresql://localhost:5432/vex'
$env:VEX_DB_USUARIO = 'vex'
$env:VEX_DB_SENHA = '<senha local>'
mvn -f backend/pom.xml spring-boot:run
```

O Hibernate valida as tabelas com `ddl-auto=validate`. Para inspecionar o
SQL criado pelo Hibernate, defina `VEX_DB_SHOW_SQL=true` antes de iniciar.
`AplicacaoSpring` é o ponto de entrada do Maven. `Aplicacao` permanece
disponível para as demonstrações de console das aulas anteriores.

```powershell
$env:VEX_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/vex_teste'
$env:VEX_TEST_DB_USUARIO = 'vex'
$env:VEX_TEST_DB_SENHA = '<senha de teste>'
mvn -f backend/pom.xml clean test
```

A conta de teste precisa poder criar schemas e a URL deve vir sem
`currentSchema`. `PersistenciaJpaIT` cria seu próprio schema temporário.
Com PostgreSQL configurado, a suíte executa 69 testes, incluindo oito
cenários JPA. Sem a URL de teste, executa os 61 testes de domínio e
integração das aulas anteriores e pula os oito cenários que exigem banco.

## Entidades e relacionamentos

| Entidade | Mapeamento e decisão |
| --- | --- |
| `Produto` | `produtos` com ID gerado, código único, saldo em `estoque` e exclusão lógica por `ativo`. |
| `Cliente` | `clientes` com ID gerado. `Pessoa` é um `@MappedSuperclass` e o CPF validado é gravado com 11 dígitos. |
| `Pedido` | `pedidos` com número único, data em `criado_em` e situação em `EnumType.STRING`. |
| `ItemPedido` | `itens_pedido` com ID gerado, quantidade e preço praticado imutável. |
| Pagamento | A estratégia de pagamento continua no domínio. A base persiste a situação, conforme o schema da A13. |

As entidades usam construtores sem argumentos protegidos para o JPA.
Os construtores de negócio mantêm as validações. Preço de produto e preço
praticado continuam em `BigDecimal` sobre `NUMERIC` sem escala fixa.
Uma escala de duas casas arredondaria valores históricos como `30.907`.

| Relação | Mapeamento | Política da A13 |
| --- | --- | --- |
| Pedido → Cliente | `@ManyToOne(fetch = LAZY)` | `RESTRICT` preserva o cliente de pedidos existentes. |
| Pedido → ItemPedido | `@OneToMany(mappedBy = "pedido")`, `cascade = ALL`, `orphanRemoval = true` | Um pedido aberto pode ser excluído com seus itens. Pedidos pagos ficam protegidos pelo domínio. |
| ItemPedido → Produto | `@ManyToOne(fetch = LAZY)` | `RESTRICT` e inativação de produto preservam o histórico. |

`PedidoRepository.findDetalhadoById` carrega cliente, itens e produtos com
um `@EntityGraph` para a leitura detalhada. As escritas mantêm as
associações carregadas sob demanda. A consulta JPQL
`listarIdsDosProdutos` projeta IDs distintos em ordem para que a
finalização bloqueie o estoque de cada produto antes de lê-lo.

## Serviços, dependências e responsabilidades

| Serviço | Dependências por construtor | Regras e transação |
| --- | --- | --- |
| `ServicoProduto` | `ProdutoRepository` | Inativa produtos e ajusta o saldo somente com o valor esperado. Edições de catálogo carregam a linha sob bloqueio. |
| `ServicoCliente` | `ClienteRepository`, `PedidoRepository` | Mantém a unicidade do CPF e impede excluir cliente com pedidos. |
| `ServicoPedido` | `PedidoRepository`, `ItemPedidoRepository`, `ClienteRepository`, `ProdutoRepository` | Edita o rascunho, finaliza uma vez e reverte baixas se faltar estoque ou o pagamento for recusado. |

Os serviços Spring recebem colaboradores finais pelo construtor. Leituras
usam `@Transactional(readOnly = true)`. As escritas são transacionais.
Na finalização, a transação bloqueia o pedido e os produtos, baixa o
estoque e muda a situação após o pagamento simulado. Rascunhos persistidos
podem ser editados sem reservar estoque. A demonstração em memória retém a
baixa feita por `Pedido.adicionarItem`, como nas aulas anteriores.

O Spring cria os serviços e repositórios, gerencia transações e delega a
geração de SQL ao Hibernate. A Vex mantém as regras de preço e estoque,
as validações, a composição do pedido, os limites da transação e a decisão
de quais dados carregar em cada consulta.

## Comparação com a A13

Contagem de linhas não vazias no pacote `persistencia`. As regras que
migraram para o domínio e os serviços ficam fora deste recorte.

| Implementação na A13 | Linhas | Implementação na A14 | Linhas |
| --- | ---: | --- | ---: |
| `ClienteDao` | 72 | `ClienteRepository` | 5 |
| `ItemPedidoDao` | 133 | `ItemPedidoRepository` | 13 |
| `PedidoDao` | 166 | `PedidoRepository` | 14 |
| `ProdutoDao` | 101 | `ProdutoRepository` | 11 |
| Conexão, exceção e contrato JDBC | 66 | Infraestrutura fornecida pelo Spring | 0 |
| **Total** | **538** | **Total** | **43** |

O pacote passou de sete tipos para quatro. As 17 chamadas dos DAOs para
abrir conexão e os 21 blocos de captura de `SQLException` saíram da
persistência. O controle agora é declarativo, e a análise de SQL passa
pelo log do Hibernate.

As quatro entidades validam o mesmo `schema.sql`. Os testes de domínio
e integração da A10/A11 permanecem. A integração JDBC foi substituída por
cenários JPA que verificam leitura do histórico, CRUD, exclusão lógica,
cascata, compra única, rollback e a regressão de estoque da A13.
A inicialização local com `spring-boot:run` e PostgreSQL 17 levou
5,322 segundos na medição registrada pelo Spring, excluindo o tempo do Maven.

## Próxima etapa

A Aula 15 concentra a exposição da API REST e a configuração do CI/CD.
