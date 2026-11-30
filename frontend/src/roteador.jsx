import { createBrowserRouter, Link } from 'react-router-dom';
import { Layout } from './Layout.jsx';

function VisaoGeral() {
  return (
    <section className="abertura">
      <h1>Visão geral</h1>
      <p>Consulte o catálogo, os clientes e os pedidos da loja.</p>
      <Link className="btn btn-vex" to="/pedidos">Ver pedidos</Link>
    </section>
  );
}

function Secao({ titulo, mensagem }) {
  return (
    <section>
      <h1>{titulo}</h1>
      <p className="painel mensagem">{mensagem}</p>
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
    children: [
      { index: true, element: <VisaoGeral /> },
      { path: 'produtos', element: <Secao titulo="Produtos" mensagem="Nenhum produto cadastrado." /> },
      { path: 'clientes', element: <Secao titulo="Clientes" mensagem="Nenhum cliente cadastrado." /> },
      { path: 'pedidos', element: <Secao titulo="Pedidos" mensagem="Nenhum pedido registrado." /> },
      { path: '*', element: <NaoEncontrada /> },
    ],
  },
]);
