import { useEffect, useRef } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';

const secoes = [
  { rota: '/', nome: 'Visão geral', icone: 'grid-1x2' },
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
          <span className="marca-simbolo" aria-hidden="true">V</span>
          <span><strong>Vex</strong><small>Gestão de pedidos</small></span>
        </Link>
        <nav className="atalhos-topo" aria-label="Atalhos da loja">
          <Link to="/produtos"><i className="bi bi-shop" aria-hidden="true" /> Catálogo</Link>
          <Link to="/pedidos"><i className="bi bi-bag" aria-hidden="true" /> Pedidos</Link>
        </nav>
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
