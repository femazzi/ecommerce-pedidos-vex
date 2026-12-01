import { useEffect, useRef } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';

const secoes = [
  { rota: '/', nome: 'Visão geral', icone: 'grid-1x2' },
  { rota: '/catalogo', nome: 'Catálogo', icone: 'shop' },
  { rota: '/produtos', nome: 'Produtos', icone: 'box-seam' },
  { rota: '/clientes', nome: 'Clientes', icone: 'people' },
  { rota: '/pedidos', nome: 'Pedidos', icone: 'receipt' },
];

export function Layout() {
  const { pathname } = useLocation();
  const anterior = useRef(pathname);
  const conteudo = useRef(null);

  useEffect(() => {
    if (anterior.current !== pathname) {
      anterior.current = pathname;
      conteudo.current?.focus();
    }
  }, [pathname]);

  return (
    <div className="estrutura">
      <a className="atalho" href="#conteudo">Pular para o conteúdo</a>
      <header className="barra">
        <Link to="/" className="marca" aria-label="Vex, visão geral">
          <span className="marca-simbolo" aria-hidden="true" />
          <strong>VEX</strong>
        </Link>
        <span className="marca-contexto">Gestão de pedidos</span>
        <span className="modo-demonstracao"><i className="bi bi-database" aria-hidden="true" /> Dados simulados</span>
      </header>
      <aside className="lateral">
        <nav className="menu" aria-label="Navegação principal">
          {secoes.map(({ rota, nome, icone }) => (
            <NavLink key={rota} to={rota} end={rota === '/'}>
              <i className={`bi bi-${icone}`} aria-hidden="true" /> {nome}
            </NavLink>
          ))}
        </nav>
      </aside>
      <main id="conteudo" className="conteudo" ref={conteudo} tabIndex={-1}>
        <Outlet />
      </main>
    </div>
  );
}
