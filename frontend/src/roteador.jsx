import { createBrowserRouter, data, isRouteErrorResponse, Link, redirect, useRouteError } from 'react-router-dom';
import { Catalogo, DetalheProduto } from './Catalogo.jsx';
import { Layout } from './Layout.jsx';
import { Listagem, colunasClientes, colunasPedidos } from './Listagem.jsx';
import { ExcluirProduto, FormProduto, Produtos } from './Produtos.jsx';
import { VisaoGeral } from './VisaoGeral.jsx';
import { api } from './servicos/apiSimulada.js';
import { ErroDados } from './servicos/dados.js';

async function carregarProduto({ params }) {
  const produto = await api.buscarProduto(params.id);
  if (!produto) throw new Response('Produto não encontrado.', { status: 404 });
  return produto;
}

function acaoFormulario(salvar, destino) {
  return async ({ request, params }) => {
    try {
      await salvar(Object.fromEntries(await request.formData()), params.id);
      return redirect(destino);
    } catch (erro) {
      if (!(erro instanceof ErroDados)) throw erro;
      return data({ erro: erro.message }, { status: 400 });
    }
  };
}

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
  const erro = useRouteError();
  if (isRouteErrorResponse(erro) && erro.status === 404) return <NaoEncontrada />;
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
      { path: 'catalogo', loader: api.listarProdutos, errorElement: <FalhaAoCarregar />, element: <Catalogo /> },
      { path: 'catalogo/:id', loader: carregarProduto, errorElement: <FalhaAoCarregar />, element: <DetalheProduto /> },
      { path: 'produtos', loader: api.listarProdutos, errorElement: <FalhaAoCarregar />, element: <Produtos /> },
      { path: 'produtos/novo', action: acaoFormulario(api.salvarProduto, '/produtos'), element: <FormProduto /> },
      { path: 'produtos/:id/editar', loader: carregarProduto, action: acaoFormulario(api.salvarProduto, '/produtos'), errorElement: <FalhaAoCarregar />, element: <FormProduto /> },
      { path: 'produtos/:id/excluir', loader: carregarProduto, action: acaoFormulario((_, id) => api.inativarProduto(id), '/produtos'), errorElement: <FalhaAoCarregar />, element: <ExcluirProduto /> },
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
