import { Link, useLoaderData } from 'react-router-dom';
import { TabelaRegistros, colunasPedidos } from './Listagem.jsx';

export function VisaoGeral() {
  const resumo = useLoaderData();
  const atalhos = [
    ['bi-receipt', resumo.pedidosPendentes, 'Pedidos pendentes', '/pedidos?situacao=PENDENTE'],
    ['bi-box-seam', resumo.semEstoque, 'Produtos sem estoque', '/produtos?estoque=zerado'],
    ['bi-people', resumo.clientes, 'Clientes cadastrados', '/clientes'],
  ];

  return (
    <div className="visao-geral">
      <section className="vitrine" aria-labelledby="inicio">
        <div className="vitrine-texto">
          <h1 id="inicio">Visão geral da loja</h1>
          <p>Catálogo de acessórios para sua mesa.</p>
          <Link className="btn btn-vex" to="/catalogo">
            Abrir catálogo <i className="bi bi-arrow-right" aria-hidden="true" />
          </Link>
        </div>
        <img
          src={`${import.meta.env.BASE_URL}mesa-acessorios.webp`}
          alt="Teclado, mouse e fone sobre uma mesa"
          width={1536}
          height={1024}
        />
      </section>
      <nav className="atalhos-loja" aria-label="Operação da loja">
        {atalhos.map(([icone, total, titulo, destino]) => (
          <Link to={destino} key={destino}>
            <i className={`bi ${icone}`} aria-hidden="true" />
            <span>
              <strong>{total}</strong> {titulo}
            </span>
            <i className="bi bi-chevron-right" aria-hidden="true" />
          </Link>
        ))}
      </nav>
      <section className="painel" aria-labelledby="pedidos">
        <header className="painel-cabecalho">
          <h2 id="pedidos">Pedidos recentes</h2>
          <Link className="link-painel" to="/pedidos">
            Ver todos os pedidos
          </Link>
        </header>
        <TabelaRegistros
          titulo="Pedidos da loja"
          mensagem="Nenhum pedido registrado."
          colunas={colunasPedidos}
          registros={resumo.pedidos}
        />
      </section>
    </div>
  );
}
