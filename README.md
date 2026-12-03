# Sistema de Gestão de Pedidos para E-commerce

Projeto Integrador da Unidade Curricular **Desenvolvimento Back-end**
Curso Superior de Tecnologia em **Análise e Desenvolvimento de Sistemas** — Turma **CSTADS601**

---

## Equipe Vex

| Integrante                | Função                          |
| ------------------------- | ------------------------------- |
| **Felipe Mazzi**          | Responsável do dia              |
| **Eduardo Duran Teodoro** | Desenvolvimento e apoio técnico |

---

## Contextualização

O desenvolvimento back-end é uma competência essencial para a construção de sistemas estruturados, seguros e escaláveis. Este projeto tem como objetivo aplicar conceitos de **Programação Orientada a Objetos (POO)**, **versionamento com Git**, **testes automatizados** e **boas práticas de arquitetura de software**, simulando um ambiente real de desenvolvimento em equipe.

A atividade foi proposta na **Situação de Aprendizagem Desafiadora — Sistema de Gestão de Pedidos para E-commerce**, na qual uma equipe de desenvolvimento deve construir um sistema capaz de gerenciar produtos, clientes, pedidos e pagamentos, permitindo futura integração com outros sistemas e evolução contínua da aplicação.

---

## Objetivo do Projeto

Desenvolver um **sistema completo de gestão de pedidos para um e-commerce**, contemplando:

* Cadastro e gerenciamento de **produtos**;
* Cadastro e gerenciamento de **clientes**;
* Criação e acompanhamento de **pedidos**;
* Processamento de **pagamentos**;
* Aplicação dos princípios de **POO**;
* Uso de **Git/GitHub** com fluxo colaborativo;
* Implementação de **testes automatizados**;
* Persistência com **Spring Boot**, com **API RESTful** e **CI/CD** nas próximas etapas.

---

## Funcionalidades Previstas

* [ ] Cadastro e Gerenciamento de produtos
* [ ] Cadastro e Gerenciamento de clientes
* [ ] Criação e Gerenciamento de pedidos
* [ ] Processamento de pagamentos (Pix, boleto e cartão)
* [ ] Tratamento de exceções
* [ ] Testes unitários e integração
* [ ] Persistência em banco de dados
* [ ] API RESTful para consumo pelo front-end
* [ ] Pipeline de integração contínua (CI/CD)

---

## Tecnologias Utilizadas

| Tecnologia | Finalidade                       |
| ---------- | -------------------------------- |
| **Java**   | Linguagem principal              |
| **Maven**  | Gerenciamento de dependências    |
| **Spring Boot e Spring Data JPA** | Aplicação e persistência |
| **PostgreSQL** | Banco de dados |
| **JUnit 5, Mockito e JaCoCo** | Testes e cobertura |
| **Git**    | Controle de versão               |
| **GitHub** | Repositório remoto e colaboração |

### Tecnologias previstas para evolução

* GitHub Actions
* Swagger / OpenAPI

---

## Estrutura do Projeto

```text
ecommerce-pedidos-vex/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/vex/ecommerce/
│       │   │   ├── modelo/
│       │   │   ├── persistencia/
│       │   │   ├── servico/
│       │   │   ├── excecao/
│       │   │   └── util/
│       │   └── resources/
│       └── test/
├── frontend/
├── docs/
├── README.md
├── LICENSE.txt
└── .gitignore
```

---

## Evolução do Projeto por Aula

| Aula   | Entrega                                                          |
| ------ | ---------------------------------------------------------------- |
| **01** | Estrutura inicial do repositório e README                        |
| **02** | Fluxo de branches e Pull Request                                 |
| **03** | Classe utilitária (`Utils`)                                      |
| **04** | Classes de domínio: `Produto`, `Cliente`, `Pedido`, `ItemPedido` |
| **05** | Encapsulamento e abstração                                       |
| **06** | Herança para formas de pagamento                                 |
| **07** | Relacionamentos entre entidades                                  |
| **08** | Polimorfismo no módulo de pagamento                              |
| **09** | Tratamento de exceções                                           |
| **10** | Testes unitários                                                 |
| **11** | Testes de integração                                             |
| **12** | Persistência — Create e Read                                     |
| **13** | Persistência — Update, Delete e Repository                       |
| **14** | Migração para Spring Boot                                        |
| **15** | API REST + CI/CD                                                 |
| **16** | Documentação final, deploy e apresentação                        |

---

## Critérios Técnicos Considerados

O projeto será desenvolvido observando os principais critérios definidos para a UC:

* Aplicação adequada de **POO**;
* Uso de **encapsulamento, abstração, herança e polimorfismo**;
* Commits **descritivos e organizados**;
* Utilização de **branches** e **merge requests**;
* Implementação de **testes automatizados**;
* Cobertura mínima de **70%**;
* Configuração de **pipeline CI/CD**;
* Documentação técnica da arquitetura e das decisões de projeto.

---

## Como Executar

### Pré-requisitos

* Java 17 ou superior
* Maven 3.9+
* Git

### Clonar o repositório

```bash
git clone https://github.com/femazzi/ecommerce-pedidos-vex.git
cd ecommerce-pedidos-vex
```

> **Observação:** nesta etapa inicial do projeto algumas funcionalidades ainda estão em desenvolvimento e serão adicionadas progressivamente ao longo das aulas.

---

## Entregas Esperadas ao Final do Semestre

* Código-fonte **organizado e versionado**;
* Histórico consistente de commits;
* **Testes unitários e de integração**;
* Cobertura significativa de testes;
* **Documentação técnica detalhada**;
* **Pipeline CI/CD funcional**;
* Relatório técnico com justificativas de **arquitetura e design patterns** adotados.

---

## Regras da Equipe

1. Respeitar os prazos definidos em aula;
2. Realizar commits frequentes e descritivos;
3. Revisar alterações antes de realizar merge;
4. Manter comunicação clara entre os integrantes;
5. Colaborar na documentação e nos testes do projeto.

---

## Divisão do Trabalho

| Integrante | Módulo | Branch |
|---|---|---|
| Eduardo Duran | Produtos | `feature/produtos` |
| Eduardo Duran | Pedidos | `feature/pedidos` |
| Felipe Mazzi | Clientes | `feature/clientes` |
| Felipe Mazzi | Pagamentos | `feature/pagamentos` |

### Responsabilidades

**Eduardo Duran**
- Responsável pelo módulo de Produto. 
- Criar o esqueleto da classe `Produto`.
- Preparar a estrutura de testes do módulo.
- Manter a documentação relacionada ao módulo de Produto.

**Felipe Mazzi**
- Responsável pelo módulo de Cliente.
- Criar o esqueleto da classe `Cliente`.
- Preparar a estrutura de testes do módulo.
- Manter a documentação relacionada ao módulo de Cliente.

---

## Fluxo de Trabalho

Para manter o projeto organizado, a equipe seguirá o fluxo:

1. A branch `main` representa a versão principal e estável do projeto.
2. Cada integrante deve trabalhar em sua própria branch.
3. As branches de funcionalidades seguirão o padrão:
   `feature/nome-do-modulo`
4. Nenhum integrante deve realizar commits diretamente na `main`.
5. As alterações devem ser enviadas por meio de um Pull Request.
6. Todo Pull Request deverá ser revisado e aprovado antes do merge.
7. Os commits devem ser pequenos e representar uma única alteração.
8. Após o merge, a branch da funcionalidade poderá ser excluída.

### Padrão de Commits

Os commits seguirão o padrão:

`tipo: descrição da alteração`

### Convenção de Branches

As branches seguirão o padrão:

`feature/nome-do-modulo`

---

## Decisões das Aulas 05 e 06

O [registro de herança da Aula 06](docs/a06-registro-de-heranca.md) detalha as regras de pagamento, a decisão de composição e o diagrama editável.

O domínio passou a aplicar encapsulamento com validações nos setters,
construtores e métodos que alteram estado. O código do produto, documentos,
números de pedido e dados internos dos itens não podem ser alterados
diretamente. A coleção de itens de `Pedido` é exposta como somente leitura.

Foram preservadas as decisões de negócio da equipe Vex:

* Valor por quilo iniciado: R$ 7,50;
* Frete mínimo: R$ 12,00;
* Frete grátis a partir de R$ 300,00;
* Taxa de desconto: 10%;
* Desconto máximo: R$ 100,00.

A migração monetária de `double` para `BigDecimal` alterou cinco arquivos:
`Produto`, `ItemPedido`, `Pedido`, `PedidoUtils` e `Aplicacao`. Os cálculos
passaram a usar `add`, `multiply` e `compareTo`, preservando os resultados
anteriores.

Foi criada a hierarquia `Pessoa`, com as subclasses `Cliente` e `Funcionario`,
e a hierarquia de pagamentos composta por `FormaPagamento`, `CartaoCredito`,
`Boleto` e `Pix`. O processamento é demonstrado por polimorfismo, sem
condicionais de tipo.

A proposta de fazer `CarrinhoDeCompras` estender `ArrayList<ItemPedido>` foi
recusada porque um carrinho não é uma lista. Essa herança também exporia
operações como `clear()` sem passar pelas regras do domínio. A alternativa
adotada é composição: uma lista privada de itens, modificada apenas pelos
métodos de negócio e exposta como coleção somente leitura.

---

## Decisões da Aula 07

O pedido cria seus próprios itens e preserva o preço praticado em cada inclusão.
Adições do mesmo produto geram linhas separadas, permitindo registrar preços diferentes.
O pagamento é opcional durante a montagem e só fica vinculado após aprovação.
Consulte o [modelo de domínio](docs/a07-modelo-de-dominio.md) para ver o diagrama e reproduzir os cenários de integridade.

---

## Decisões da Aula 08

O pedido usa o contrato `ProcessadorPagamento`. O boleto fica pendente até a
compensação e o vale-compras demonstra a extensão do módulo sem mudar o domínio existente.
O [registro funcional](docs/a08-testes-funcionais.md) descreve os cenários e a prova de extensão.

---

## Decisões da Aula 09

Cadastro, estoque e pagamento distinguem entradas inválidas de falhas de negócio recuperáveis.
O [mapa de exceções](docs/a09-mapa-de-excecoes.md) registra os tipos, as orientações
exibidas no console e os cenários que servirão de base aos testes da Aula 10.

---

## Decisões da Aula 10

O domínio e o cadastro passam a ter testes unitários em JUnit 5, incluindo
os cenários do mapa de exceções. A suíte registra 57 testes e 89,3% de
cobertura de linhas no domínio. Consulte o [plano de testes](docs/a10-plano-de-testes.md)
para reproduzir a execução e conferir a cobertura por classe.

---

## Decisões da Aula 11

Os testes de integração verificam aprovação, recusa com nova tentativa,
bloqueio de pedido vazio e compensação do boleto. A suíte completa executa
61 testes e cobre 93,9% das linhas do domínio. Confira a comparação com a
Aula 10 no [relatório de cobertura](docs/a11-relatorio-de-cobertura.md).

---

## Decisões da Aula 12

O PostgreSQL armazena produtos, clientes, pedidos e itens com chaves
geradas pelo banco. Os DAOs JDBC oferecem inclusão e consulta e preservam
os preços praticados como `BigDecimal`. Veja a [configuração e a prova de
persistência](docs/a12-persistencia-jdbc.md).

---

## Decisões da Aula 13

Os quatro DAOs JDBC implementam o contrato `Repositorio`. Produtos saem
do catálogo por inativação. Clientes com pedidos e pedidos pagos ficam
protegidos. A exclusão de um pedido aberto remove seus itens em cascata.
A finalização grava pedido, itens e baixa de estoque na mesma transação.
Veja as [políticas, os testes e a migração do banco](docs/a13-crud-transacional.md).

---

## Decisões da Aula 14

O back-end roda em Spring Boot 3.5.16 com Java 17. Quatro entidades JPA
mapeiam o schema PostgreSQL existente. O Spring Data gera os repositórios
e os serviços controlam as transações, incluindo a finalização do pedido.
As validações de domínio e as políticas de exclusão continuam valendo.
Veja como [iniciar, testar e conferir o registro da migração](docs/a14-migracao-spring.md).

---

## Decisões da Aula 15

A API REST expõe produtos, clientes, pedidos e itens em JSON, com DTOs
validados e respostas de erro padronizadas. O pagamento simulado confirma
o pedido, baixa o estoque e grava o comprovante em uma transação.
O pipeline verifica Java com PostgreSQL e React com Playwright.
Consulte o [contrato e o roteiro de teste da API](docs/a15-api-rest.md).

---

## Frontend

O React oferece catálogo navegável, gestão de produtos e clientes,
carrinho persistente, checkout simulado e acompanhamento de pedidos.
No modo padrão, produtos, clientes e pedidos são gravados pela API no
PostgreSQL. O modo de demonstração roda com dados fictícios no navegador.
Consulte o [guia do frontend](frontend/README.md) para rodar a aplicação
e reproduzir os testes de interface.

---

## Licença MIT

Projeto **acadêmico**, desenvolvido para fins educacionais na **Faculdade de Tecnologia SENAI "Antonio Adolpho Lobbe"**.

---

## Status do Projeto

**Em desenvolvimento — Aula 15**
