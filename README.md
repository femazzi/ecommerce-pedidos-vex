# Vex · Sistema de Gestão de Pedidos

Aplicação acadêmica de e-commerce para cadastrar produtos e clientes, montar pedidos, simular pagamentos e acompanhar entregas. O React consome uma API REST em Spring Boot, com persistência em PostgreSQL.

Projeto da UC **Desenvolvimento Back-end** do curso de **Análise e Desenvolvimento de Sistemas**, turma **CSTADS601**, na Faculdade de Tecnologia SENAI "Antonio Adolpho Lobbe".

[Como executar](#como-executar) · [API REST](#api-rest) · [Testes](#testes) · [Demo da Aula 16](docs/demo/README.md) · [Matriz de Contribuições](#matriz-de-contribuições)

## Funcionalidades

- Catálogo com filtros por nome, categoria e preço. O cadastro de produtos permite editar dados, ajustar estoque e inativar itens.
- Cadastro e edição de clientes com validação de CPF, e-mail, telefone e CEP. A API permite excluir clientes sem pedidos.
- Carrinho persistido no navegador e checkout integrado ao PostgreSQL.
- Pagamentos simulados por Pix, cartão e boleto no React. A API também oferece vale-compras.
- Acompanhamento de pedidos com comprovante e histórico de situação. A recusa mantém o carrinho e o estoque. A confirmação do pagamento dá baixa no estoque em uma transação.

## Como executar

### Pré-requisitos

| Ferramenta | Versão ou uso |
| --- | --- |
| Git | Clonar o repositório |
| Java e Maven | JDK 17 e Maven 3.9+ |
| Node.js e npm | Node.js 20.19+ na linha 20 ou 22.12+ |
| PostgreSQL | Banco local. Os exemplos usam PostgreSQL 17 em Docker |
| PowerShell | Shell dos exemplos abaixo |

Execute os comandos a partir da raiz do repositório.

```powershell
git clone https://github.com/femazzi/ecommerce-pedidos-vex.git
cd ecommerce-pedidos-vex
```

### 1. Preparar o PostgreSQL

Na primeira execução com Docker, escolha uma senha local e crie o container. O PostgreSQL ficará acessível apenas pela interface local, na porta 5432.

```powershell
$env:POSTGRES_PASSWORD = Read-Host 'Senha do PostgreSQL local' -MaskInput
docker run -d --name vex-postgres -p 127.0.0.1:5432:5432 -e POSTGRES_DB=vex -e POSTGRES_USER=vex -e POSTGRES_PASSWORD postgres:17
Remove-Item Env:POSTGRES_PASSWORD

docker exec vex-postgres pg_isready -h 127.0.0.1 -U vex -d vex
```

Quando o banco aceitar conexões, aplique o schema uma vez no banco vazio. Nas próximas execuções, use `docker start vex-postgres` se o container estiver parado.

```powershell
Get-Content -Raw backend/src/main/resources/schema.sql |
  docker exec -i vex-postgres psql -v ON_ERROR_STOP=1 -1 -U vex -d vex
```

Para um PostgreSQL já instalado, configure um usuário e um banco local, aplique o [schema inicial](backend/src/main/resources/schema.sql) e ajuste a URL e as credenciais abaixo. Para um banco de uma versão anterior do projeto, confira a ordem das [migrações](docs/a15-api-rest.md#executar-e-conferir).

### 2. Iniciar o back-end

No primeiro terminal, configure a conexão e rode o Spring Boot. Quando solicitado, informe a senha definida no passo anterior.

```powershell
$env:VEX_DB_URL = 'jdbc:postgresql://127.0.0.1:5432/vex'
$env:VEX_DB_USUARIO = 'vex'
$env:VEX_DB_SENHA = Read-Host 'Senha do PostgreSQL local' -MaskInput
$env:SERVER_ADDRESS = '127.0.0.1'
mvn -f backend/pom.xml spring-boot:run
```

### 3. Iniciar o frontend

Em outro terminal, instale as dependências e inicie o Vite.

```powershell
npm --prefix frontend ci
npm --prefix frontend run dev
```

Abra o endereço informado no terminal. Por padrão, o React usa a API e o Vite encaminha `/api` para `http://127.0.0.1:8080`. Se o Spring estiver em outra porta local, defina `VEX_API_PROXY` antes de iniciar o Vite.

O banco de desenvolvimento começa vazio. Cadastre produtos e clientes pela interface ou siga o [guia da demo](docs/demo/README.md) para rodar a apresentação com dados fictícios e consultas SQL. Para navegar só com os dados da simulação no navegador, execute o Vite com `$env:VITE_VEX_MODO = 'simulado'`. Para voltar à API, execute `Remove-Item Env:VITE_VEX_MODO` e reinicie o Vite.

O ambiente é acadêmico. O pagamento é simulado e a API não exige autenticação. Use dados fictícios e mantenha a execução em um ambiente local ou de acesso restrito.

## API REST

A API do Spring roda localmente em `http://localhost:8080/api`.

| Recurso | Rotas principais |
| --- | --- |
| Produtos | `/produtos`, `/produtos/{id}`, `/produtos/{id}/estoque` |
| Clientes | `/clientes`, `/clientes/{id}` |
| Pedidos e itens | `/pedidos`, `/pedidos/{id}`, `/pedidos/{id}/itens` |
| Checkout e pagamento | `/pedidos/checkout/{chave}`, `/pedidos/{id}/pagamentos`, `/pedidos/{id}/situacao` |

Para verificar se o back-end responde, rode `Invoke-RestMethod http://127.0.0.1:8080/api/produtos`. O banco novo retorna uma lista vazia.

O [contrato da API](docs/a15-api-rest.md) descreve os métodos HTTP, as validações e os erros. A [coleção Postman](docs/Vex-A15.postman_collection.json) permite testar os endpoints em um banco descartável.

## Arquitetura e decisões

```text
React → API REST Spring Boot → serviços transacionais → Spring Data JPA → PostgreSQL
```

| Caminho | Conteúdo |
| --- | --- |
| [backend/](backend/) | Código Java em `com.vex.ecommerce`. Os pacotes `api`, `servico`, `modelo`, `persistencia`, `excecao` e `util` reúnem as camadas do sistema |
| [backend/src/main/resources/](backend/src/main/resources/) | Configuração do Spring, schema e migrações SQL |
| [frontend/](frontend/) | Interface React, camada de acesso à API, Bootstrap e testes com Playwright |
| [docs/](docs/) | Diagramas, decisões das aulas, contrato da API e material da apresentação |
| [.github/workflows/ci.yml](.github/workflows/ci.yml) | Verificações automatizadas em pushes e pull requests |

- O pedido compõe seus itens e preserva o preço praticado em cada linha. O Java calcula o total com `BigDecimal`. O React soma os valores exatos antes de arredondar para exibição.
- O domínio usa `ProcessadorPagamento`, implementado por estratégias de pagamento. No modo API, um pedido pendente só dá baixa no saldo quando o pagamento é confirmado. O checkout usa uma chave para recuperar a mesma compra em caso de reenvio.
- O código do produto, o CPF e o número do pedido ficam fixos. A remoção de produto o inativa e preserva seus relacionamentos.
- As regras didáticas de `PedidoUtils` incluem frete de R$ 7,50 por quilo iniciado, mínimo de R$ 12,00, frete grátis a partir de R$ 300,00 e desconto de 10% limitado a R$ 100,00. O checkout web apresenta o total dos itens.

## Testes

### Back-end

Com o container de desenvolvimento iniciado, crie uma base de testes separada uma vez. Os testes de integração criam um schema temporário.

```powershell
docker exec vex-postgres createdb -U vex vex_teste
$env:VEX_TEST_DB_URL = 'jdbc:postgresql://127.0.0.1:5432/vex_teste'
$env:VEX_TEST_DB_USUARIO = 'vex'
$env:VEX_TEST_DB_SENHA = Read-Host 'Senha do PostgreSQL local' -MaskInput
mvn -f backend/pom.xml clean verify
```

A suíte roda com JUnit 5 e Mockito. Abra `backend/target/site/jacoco/index.html` para ver a cobertura. Sem `VEX_TEST_DB_URL`, os cenários que exigem PostgreSQL são pulados.

### Frontend

```powershell
cd frontend
npm ci
npm run lint
npm run format:check
npm test
npm run build
npx playwright install chromium
npm run test:e2e
```

Por padrão, a suíte de navegador roda em modo simulado. Para o teste ponta a ponta com Spring e PostgreSQL, inicie o back-end em um banco descartável, defina `VEX_API_PROXY` e execute novamente `npm run test:e2e`. O [guia do frontend](frontend/README.md#testar) descreve os dois perfis. O [GitHub Actions](https://github.com/femazzi/ecommerce-pedidos-vex/actions) também executa os fluxos com PostgreSQL.

## Evolução por aula

| Aulas | Registro |
| --- | --- |
| 01–05 | Estrutura do repositório, branches, `PedidoUtils`, domínio, encapsulamento e migração para `BigDecimal` |
| 06–08 | [Herança](docs/a06-registro-de-heranca.md), [composição e diagrama do domínio](docs/a07-modelo-de-dominio.md) e [polimorfismo de pagamento](docs/a08-testes-funcionais.md) |
| 09–11 | [Mapa de exceções](docs/a09-mapa-de-excecoes.md), [testes unitários](docs/a10-plano-de-testes.md) e [integração e cobertura](docs/a11-relatorio-de-cobertura.md) |
| 12–14 | [JDBC inicial](docs/a12-persistencia-jdbc.md), [CRUD transacional](docs/a13-crud-transacional.md) e [migração para Spring Boot](docs/a14-migracao-spring.md) |
| 15–16 | [API e CI](docs/a15-api-rest.md), [frontend integrado](frontend/README.md) e [demo local com dados e consultas](docs/demo/README.md) |

## Matriz de Contribuições

| Integrante | Aulas e módulos | Arquivos principais | Evidências no Git | O que demonstra |
| --- | --- | --- | --- | --- |
| **Felipe Mazzi** | Clientes (A01–02), encapsulamento e pagamentos (A04–06 e A08), testes unitários (A10), JDBC inicial (A12), migração JPA (A14) e integração de catálogo e cadastros. | `Cliente.java`, `ProcessadorPagamento.java`, `ClienteTest.java`, `ServicoProduto.java`, `ProdutoRepository.java`, `Produtos.jsx` e `Clientes.jsx`. | [Cliente · `5cec076`](https://github.com/femazzi/ecommerce-pedidos-vex/commit/5cec076), [contrato de pagamento · `17662ad`](https://github.com/femazzi/ecommerce-pedidos-vex/commit/17662ad), [testes · `b2e7328`](https://github.com/femazzi/ecommerce-pedidos-vex/commit/b2e7328), [PR #10 · JDBC](https://github.com/femazzi/ecommerce-pedidos-vex/pull/10), [PR #13 · JPA](https://github.com/femazzi/ecommerce-pedidos-vex/pull/13), [PR #17 · Catálogo e cadastros](https://github.com/femazzi/ecommerce-pedidos-vex/pull/17) e [aprovação do #18](https://github.com/femazzi/ecommerce-pedidos-vex/pull/18#pullrequestreview-6179940525). | Inicia o Spring Boot, cadastra produto e cliente no React e confere os registros no banco. Abre a entidade JPA e seu repositório. |
| **Eduardo Duran Teodoro** | Produtos (A01–02), composição e regras do pedido (A07), exceções (A09), testes de integração (A11), CRUD transacional (A13), API e CI (A15) e integração do checkout. | `Produto.java`, `Pedido.java`, `ItemPedido.java`, `EstoqueInsuficienteException.java`, `PedidoIT.java`, `PagamentoRecusadoIT.java`, `ServicoPedido.java`, `PedidoController.java` e `Checkout.jsx`. | [Produto · `648c41a`](https://github.com/femazzi/ecommerce-pedidos-vex/commit/648c41a), [composição · `1b5fe0d`](https://github.com/femazzi/ecommerce-pedidos-vex/commit/1b5fe0d), [rollback · `0ad90d5`](https://github.com/femazzi/ecommerce-pedidos-vex/commit/0ad90d5), [PR #12 · CRUD transacional](https://github.com/femazzi/ecommerce-pedidos-vex/pull/12), [PR #16 · API e CI](https://github.com/femazzi/ecommerce-pedidos-vex/pull/16), [PR #18 · Checkout](https://github.com/femazzi/ecommerce-pedidos-vex/pull/18) e [aprovação do #17](https://github.com/femazzi/ecommerce-pedidos-vex/pull/17#pullrequestreview-6179897020). | Monta o pedido com dois itens, provoca a recusa, aprova por Pix e mostra o comprovante e a baixa no estoque. Abre o teste de integração do fluxo. |

O [guia da demo da Aula 16](docs/demo/README.md) reúne os dados fictícios,
os `SELECT` e a sequência da apresentação.

## Fluxo de trabalho

A branch `main` é protegida. Use branches como `feature/nome-do-modulo`, registre commits pequenos no formato `tipo: descrição` e envie as mudanças por pull request. A equipe revisa o diff e confere os checks antes do merge.

## Licença MIT

Projeto acadêmico distribuído sob a [licença MIT](LICENSE.txt).

## Status do Projeto

**Aulas 01 a 15 implementadas. Aula 16 em preparação para a apresentação.** O roteiro usa uma instância local com PostgreSQL e dados fictícios.
