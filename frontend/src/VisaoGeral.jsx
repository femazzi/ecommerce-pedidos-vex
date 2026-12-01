import { Link, useLoaderData } from 'react-router-dom';
import { TabelaRegistros, colunasPedidos } from './Listagem.jsx';

export function VisaoGeral() {
  const resumo = useLoaderData();

  return (
    <>
      <div className="cabecalho-pagina">
        <h1>Visão geral da loja</h1>
        <Link className="btn btn-vex" to="/pedidos">
          Ver pedidos <i className="bi bi-arrow-right" aria-hidden="true" />
        </Link>
      </div>
      <div className="visao-geral">
        <section className="painel painel-pedidos" aria-labelledby="pedidos">
          <header className="painel-cabecalho">
            <h2 id="pedidos">Pedidos</h2>
            <span className="situacao">{resumo.pedidosPendentes} pendente(s)</span>
          </header>
          <TabelaRegistros
            titulo="Pedidos da loja"
            mensagem="Nenhum pedido registrado."
            colunas={colunasPedidos}
            registros={resumo.pedidos}
          />
        </section>
        <section className="painel painel-catalogo" aria-labelledby="catalogo">
          <img
            src={`${import.meta.env.BASE_URL}mesa-acessorios.webp`}
            alt="Teclado, mouse e fone sobre uma mesa"
            width={1536}
            height={1024}
          />
          <div className="catalogo-conteudo">
            <h2 id="catalogo">Catálogo</h2>
            <p>
              {resumo.produtos} {resumo.produtos === 1 ? 'produto' : 'produtos'} · {resumo.semEstoque} sem
              estoque
            </p>
            <Link className="link-painel" to="/catalogo">
              Abrir catálogo <i className="bi bi-arrow-right" aria-hidden="true" />
            </Link>
          </div>
        </section>
        <section className="linha-clientes" aria-labelledby="clientes">
          <span className="simbolo-clientes">
            <i className="bi bi-people" aria-hidden="true" />
          </span>
          <div>
            <h2 id="clientes">Clientes</h2>
            <p>
              {resumo.clientes} {resumo.clientes === 1 ? 'cliente cadastrado' : 'clientes cadastrados'}
            </p>
          </div>
          <Link className="link-painel" to="/clientes">
            Ver clientes <i className="bi bi-arrow-right" aria-hidden="true" />
          </Link>
        </section>
      </div>
    </>
  );
}
