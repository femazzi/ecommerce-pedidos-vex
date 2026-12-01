# Frontend Vex

Base React da Aula 12 para a gestão de pedidos. A barra superior identifica a Vex e o ambiente de demonstração. O menu lateral reúne todos os módulos e fica horizontal em telas estreitas. A visão geral destaca os pedidos e o estoque do catálogo.

## Executar

Com Node.js 20.19+ ou 22.12+ e npm, execute na raiz do repositório:

```powershell
cd frontend
npm ci
npm run dev
```

Abra o endereço mostrado pelo Vite. Para validar a base, navegue pelas três listas, abra /rota-inexistente e use Tab para verificar o foco e o atalho ao conteúdo.

```powershell
npm run lint
npm run build
```

React Router carrega as listas por meio de `src/servicos/apiSimulada.js`. Esse módulo concentra as consultas que futuramente chamarão a API Java. A base atual oferece listagens de leitura. Edição, carrinho, checkout e acompanhamento são etapas seguintes.
