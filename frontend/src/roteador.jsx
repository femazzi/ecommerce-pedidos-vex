import { createBrowserRouter, Link } from 'react-router-dom';
import { Layout } from './Layout.jsx';
import { Listagem, colunasClientes, colunasPedidos, colunasProdutos } from './Listagem.jsx';
import { VisaoGeral } from './VisaoGeral.jsx';
import { api } from './servicos/apiSimulada.js';

async function carregarResumo() {
  const [produtos, clientes, pedidos] = await Promise.all([
    api.listarProdutos(), api.listarClientes(), api.listarPedidos(),
  ]);
  return {
    produtos: produtos.length,
    clientes: clientes.length,
    semEstoque: produtos.filter(produto => produto.estoque === 0).length,
    pedidosAbertos: pedidos.filter(pedido => pedido.situacao === 'ABERTO').length,
    pedidos: pedidos.slice(0, 4),
  };
}

function FalhaAoCarregar() {
  return (
    <section>
      <h1>Não foi possível carregar os dados</h1>
      <p>Tente novamente recarregando a página.</p>
      <button className="btn btn-vex" onClick={() => window.location.reload()}>Tentar novamente</button>
    </section>
  );
}

function NaoEncontrada() {
  return (
    <section>
      <h1>Página não encontrada</h1>
      <p>Confira o endereço ou volte à visão geral.</p>
      <Link className="btn btn-vex" to="/">Voltar à visão geral</Link>
    </section>
  );
}

export const roteador = createBrowserRouter([
  {
    path: '/',
    element: <Layout />,
    hydrateFallbackElement: <main className="conteudo" role="status">Carregando…</main>,
    children: [
      { index: true, loader: carregarResumo, errorElement: <FalhaAoCarregar />, element: <VisaoGeral /> },
      {
        path: 'produtos',
        loader: api.listarProdutos,
        errorElement: <FalhaAoCarregar />,
        element: <Listagem titulo="Produtos" mensagem="Nenhum produto cadastrado." colunas={colunasProdutos} />,
      },
      {
        path: 'clientes',
        loader: api.listarClientes,
        errorElement: <FalhaAoCarregar />,
        element: <Listagem titulo="Clientes" mensagem="Nenhum cliente cadastrado." colunas={colunasClientes} />,
      },
      {
        path: 'pedidos',
        loader: api.listarPedidos,
        errorElement: <FalhaAoCarregar />,
        element: <Listagem titulo="Pedidos" mensagem="Nenhum pedido registrado." colunas={colunasPedidos} />,
      },
      { path: '*', element: <NaoEncontrada /> },
    ],
  },
]);
