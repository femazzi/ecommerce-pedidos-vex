import {
  createBrowserRouter,
  data,
  isRouteErrorResponse,
  Link,
  redirect,
  useRouteError,
} from 'react-router-dom';
import { Catalogo, DetalheProduto } from './Catalogo.jsx';
import { Carrinho } from './Carrinho.jsx';
import { Checkout } from './Checkout.jsx';
import { Clientes, FormCliente } from './Clientes.jsx';
import { Layout } from './Layout.jsx';
import { DetalhePedido, Pedidos } from './Pedidos.jsx';
import { ExcluirProduto, FormProduto, Produtos } from './Produtos.jsx';
import { VisaoGeral } from './VisaoGeral.jsx';
import { api } from './servicos/api.js';
import { ErroDados } from './servicos/dados.js';

function carregarPorId(buscar) {
  return async ({ params }) => {
    const registro = await buscar(params.id);
    if (!registro) throw new Response('Registro não encontrado.', { status: 404 });
    return registro;
  };
}

const carregarProduto = carregarPorId(api.buscarProduto);
const carregarCliente = carregarPorId(api.buscarCliente);
const carregarPedido = carregarPorId(api.buscarPedido);

function acaoFormulario(salvar, destino) {
  return async ({ request, params }) => {
    try {
      const retorno = await salvar(Object.fromEntries(await request.formData()), params.id);
      if (typeof destino === 'function') return redirect(destino(retorno));
      return destino ? redirect(destino) : retorno;
    } catch (erro) {
      if (!(erro instanceof ErroDados)) throw erro;
      return data({ erro: erro.message }, { status: 400 });
    }
  };
}

const acaoCarrinho = acaoFormulario(async ({ acao, produtoId, quantidade }) => {
  if (acao === 'adicionar') {
    await api.adicionarAoCarrinho(produtoId, quantidade);
    return { mensagem: 'Adicionado ao carrinho.' };
  }
  if (acao === 'atualizar') {
    await api.atualizarCarrinho(produtoId, quantidade);
    return { mensagem: 'Quantidade atualizada.' };
  }
  if (acao === 'remover') {
    await api.removerDoCarrinho(produtoId);
    return { mensagem: 'Item removido.' };
  }
  throw new ErroDados('Operação de carrinho inválida.');
});

async function carregarCheckout() {
  const [carrinho, clientes] = await Promise.all([api.lerCarrinho(), api.listarClientes()]);
  return { carrinho, clientes };
}

const atualizarPedido = acaoFormulario(async ({ situacao }, id) => {
  if (api.comCheckout === false) throw new ErroDados('O acompanhamento está disponível para consulta.');
  await api.atualizarSituacaoPedido(id, situacao);
  return { mensagem: 'Situação atualizada.' };
});

async function carregarResumo() {
  const [produtos, clientes, pedidos] = await Promise.all([
    api.listarProdutos(),
    api.listarClientes(),
    api.listarPedidos(),
  ]);
  return {
    produtos: produtos.length,
    clientes: clientes.length,
    semEstoque: produtos.filter((produto) => produto.estoque === 0).length,
    pedidosPendentes: pedidos.filter((pedido) => pedido.situacao === 'PENDENTE').length,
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
      <button className="btn btn-vex" onClick={() => window.location.reload()}>
        Tentar novamente
      </button>
    </section>
  );
}

function NaoEncontrada() {
  return (
    <section>
      <h1>Página não encontrada</h1>
      <p>Confira o endereço ou volte à visão geral.</p>
      <Link className="btn btn-vex" to="/">
        Voltar à visão geral
      </Link>
    </section>
  );
}

export const roteador = createBrowserRouter([
  {
    path: '/',
    loader: api.lerCarrinho,
    element: <Layout />,
    errorElement: (
      <main className="conteudo">
        <FalhaAoCarregar />
      </main>
    ),
    hydrateFallbackElement: (
      <main className="conteudo" role="status">
        Carregando…
      </main>
    ),
    children: [
      { index: true, loader: carregarResumo, errorElement: <FalhaAoCarregar />, element: <VisaoGeral /> },
      {
        path: 'catalogo',
        loader: api.listarProdutos,
        errorElement: <FalhaAoCarregar />,
        element: <Catalogo />,
      },
      {
        path: 'catalogo/:id',
        loader: carregarProduto,
        errorElement: <FalhaAoCarregar />,
        element: <DetalheProduto />,
      },
      {
        path: 'produtos',
        loader: api.listarProdutos,
        errorElement: <FalhaAoCarregar />,
        element: <Produtos />,
      },
      {
        path: 'produtos/novo',
        action: acaoFormulario(api.salvarProduto, '/produtos'),
        element: <FormProduto />,
      },
      {
        path: 'produtos/:id/editar',
        loader: carregarProduto,
        action: acaoFormulario(api.salvarProduto, '/produtos'),
        errorElement: <FalhaAoCarregar />,
        element: <FormProduto />,
      },
      {
        path: 'produtos/:id/excluir',
        loader: carregarProduto,
        action: acaoFormulario((_, id) => api.inativarProduto(id), '/produtos'),
        errorElement: <FalhaAoCarregar />,
        element: <ExcluirProduto />,
      },
      {
        path: 'clientes',
        loader: api.listarClientes,
        errorElement: <FalhaAoCarregar />,
        element: <Clientes />,
      },
      {
        path: 'clientes/novo',
        action: acaoFormulario(api.salvarCliente, '/clientes'),
        element: <FormCliente />,
      },
      {
        path: 'clientes/:id/editar',
        loader: carregarCliente,
        action: acaoFormulario(api.salvarCliente, '/clientes'),
        errorElement: <FalhaAoCarregar />,
        element: <FormCliente />,
      },
      {
        path: 'carrinho',
        loader: api.lerCarrinho,
        action: acaoCarrinho,
        errorElement: <FalhaAoCarregar />,
        element: <Carrinho />,
      },
      {
        path: 'checkout',
        loader: carregarCheckout,
        action: acaoFormulario(
          api.finalizarCompra ??
            (() => {
              throw new ErroDados('O checkout ainda não está disponível.');
            }),
          (pedido) => '/pedidos/' + pedido.id + '?compra=registrada',
        ),
        errorElement: <FalhaAoCarregar />,
        element: <Checkout />,
      },
      { path: 'pedidos', loader: api.listarPedidos, errorElement: <FalhaAoCarregar />, element: <Pedidos /> },
      {
        path: 'pedidos/:id',
        loader: carregarPedido,
        action: atualizarPedido,
        errorElement: <FalhaAoCarregar />,
        element: <DetalhePedido />,
      },
      { path: '*', element: <NaoEncontrada /> },
    ],
  },
]);
