# Frontend Vex

Aplicação React para catálogo, cadastros e gestão de pedidos. O Bootstrap
fornece formulários, botões e tabelas. Os estilos da Vex definem a marca,
o contraste e a disposição dos componentes em celular, tablet e desktop.

## Executar

Use Node.js 20.19+ ou 22.12+ e npm. Na raiz do repositório, execute:

```powershell
cd frontend
npm ci
npm run dev
```

Abra o endereço mostrado pelo Vite. Por padrão, o React usa a API no
mesmo domínio. Em desenvolvimento o Vite encaminha `/api` para
`http://127.0.0.1:8080`. Inicie o back-end com PostgreSQL conforme
o [guia da API](../docs/a15-api-rest.md). Para trocar a porta da API,
defina `VEX_API_PROXY` antes de iniciar o Vite.

Para abrir a demonstração com dados fictícios e persistência local,
defina `VITE_VEX_MODO=simulado` antes de iniciar o Vite. O carrinho da
API usa armazenamento separado do modo simulado.

## Percorrer a loja

| Tela | Fluxo |
| --- | --- |
| **Catálogo** | Busque pelo nome ou filtre por categoria e preço. Abra o produto para ver a descrição e adicionar unidades disponíveis ao carrinho. |
| **Produtos** | Cadastre e edite dados e saldo. A exclusão pede confirmação e remove o produto do catálogo, preservando seu histórico. |
| **Clientes** | Cadastre ou edite o cliente. O formulário valida CPF, e-mail, CEP e telefone. O CPF fica fixo após o cadastro. |
| **Carrinho** | Atualize quantidades, remova itens e confira subtotais antes de ir ao checkout. |
| **Checkout** | Selecione cliente, endereço e pagamento. O seletor de simulação permite testar aprovação, recusa e pendência. |
| **Pedidos** | Filtre por situação e abra os detalhes. |

No modo API, a recusa preserva o carrinho e o estoque. O pagamento
pendente abre um pedido sem reserva. A confirmação confere o estoque,
registra o comprovante e baixa as unidades uma única vez. Cancelar um
pedido pendente preserva o saldo existente. Envio e entrega aparecem na
linha do tempo após recarregar a página.

## Testar

```powershell
npm test
npm run lint
npm run format:check
npm run build
npx playwright install chromium
npm run test:e2e
```

Se o Google Chrome já estiver instalado, defina
`$env:VEX_CHROME_CHANNEL = 'chrome'` antes de executar `npm run test:e2e`.
A suíte de navegador verifica os cadastros, o checkout responsivo, a
revalidação do carrinho e a linha do tempo. O axe audita as rotas principais
com regras WCAG 2.2 AA. A suíte verifica também a navegação por teclado pelo
atalho de conteúdo e a largura em telas de 320 px.
`npm run format` aplica Prettier ao código JavaScript e JSX da aplicação e dos testes.
Para os testes no navegador com PostgreSQL, inicie a API em um banco
descartável e defina `VEX_API_PROXY` com seu endereço ao executar `npm run test:e2e`.

## Estrutura

- `src/roteador.jsx` reúne as rotas, os carregamentos e as ações de formulário.
- As telas React respondem aos dados das rotas. O carrinho compartilhado na navegação vem do carregador da rota raiz.
- `src/servicos/apiSimulada.js` concentra o contrato assíncrono e a persistência da demonstração. Preços e totais são calculados em centavos.
- `src/servicos` também contém as validações e as regras de compra.
- `test` valida as regras de serviço. `e2e` cobre as interações em navegador.
- `src/servicos/apiRest.js` adapta os dados da API ao formato das telas.
