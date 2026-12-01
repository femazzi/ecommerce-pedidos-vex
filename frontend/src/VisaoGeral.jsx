import { Link, useLoaderData } from 'react-router-dom';

const secoes = [
  { rota: '/produtos', titulo: 'Produtos', icone: 'box-seam', campo: 'produtos' },
  { rota: '/clientes', titulo: 'Clientes', icone: 'people', campo: 'clientes' },
  { rota: '/pedidos', titulo: 'Pedidos', icone: 'receipt', campo: 'pedidos' },
];

export function VisaoGeral() {
  const totais = useLoaderData();

  return (
    <>
      <section className="abertura" aria-labelledby="visao-geral">
        <div className="abertura-texto">
          <h1 id="visao-geral">Visão geral da loja</h1>
          <p>Consulte os produtos, os clientes e o andamento dos pedidos.</p>
          <Link className="btn btn-vex" to="/pedidos">
            Ver pedidos <i className="bi bi-arrow-right" aria-hidden="true" />
          </Link>
        </div>
        <img
          className="abertura-imagem"
          src={`${import.meta.env.BASE_URL}mesa-acessorios.webp`}
          alt="Teclado, mouse e fone sobre uma mesa"
          width={1536}
          height={1024}
        />
      </section>
      <section className="resumo-loja" aria-labelledby="resumo-loja">
        <div className="resumo-cabecalho">
          <h2 id="resumo-loja">Resumo da loja</h2>
          <span>Dados simulados</span>
        </div>
        <ul className="resumo-lista">
          {secoes.map(({ rota, titulo, icone, campo }) => (
            <li key={rota}>
              <Link to={rota} className="resumo-cartao">
                <i className={`bi bi-${icone} resumo-icone`} aria-hidden="true" />
                <span>{titulo}<strong>{totais[campo]}</strong></span>
                <i className="bi bi-arrow-up-right resumo-seta" aria-hidden="true" />
              </Link>
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
