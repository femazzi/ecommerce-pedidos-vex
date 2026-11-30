import { useEffect, useRef } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';

const secoes = [
  { rota: '/', nome: 'Visão geral' },
  { rota: '/produtos', nome: 'Produtos' },
  { rota: '/clientes', nome: 'Clientes' },
  { rota: '/pedidos', nome: 'Pedidos' },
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
        <nav className="menu" aria-label="Navegação principal">
          {secoes.map(({ rota, nome }) => (
            <NavLink key={rota} to={rota} end={rota === '/'}>{nome}</NavLink>
          ))}
        </nav>
      </header>
      <main id="conteudo" className="conteudo" ref={conteudo} tabIndex={-1}>
        <Outlet />
      </main>
    </div>
  );
}
