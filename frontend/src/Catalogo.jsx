import { Form, Link, useLoaderData, useSearchParams } from 'react-router-dom';
import { AdicionarAoCarrinho } from './Carrinho.jsx';
import { CabecalhoPagina, FotoProduto } from './componentes.jsx';
import { formatarMoeda } from './servicos/dados.js';

const faixas = [
  { valor: 'ate-100', rotulo: 'Até R$ 100', filtrar: (preco) => preco <= 10000 },
  { valor: '100-150', rotulo: 'De R$ 100 a R$ 150', filtrar: (preco) => preco > 10000 && preco <= 15000 },
  { valor: 'acima-150', rotulo: 'Acima de R$ 150', filtrar: (preco) => preco > 15000 },
];

function normalizar(texto) {
  return texto.normalize('NFD').replace(/\p{M}/gu, '').toLocaleLowerCase('pt-BR').trim();
}

export function Catalogo() {
  const produtos = useLoaderData();
  const [filtros] = useSearchParams();
  const busca = filtros.get('q') ?? '';
  const categoria = filtros.get('categoria') ?? '';
  const faixa = filtros.get('preco') ?? '';
  const categorias = [...new Set(produtos.map((produto) => produto.categoria))].sort((a, b) =>
    a.localeCompare(b, 'pt-BR'),
  );
  const testePreco = faixas.find((item) => item.valor === faixa)?.filtrar;
  const termo = normalizar(busca);
  const resultados = produtos.filter(
    (produto) =>
      normalizar(produto.nome).includes(termo) &&
      (!categoria || produto.categoria === categoria) &&
      (!testePreco || testePreco(produto.preco)),
  );

  return (
    <section>
      <CabecalhoPagina titulo="Catálogo">
        <Link className="btn btn-outline-secondary" to="/produtos">
          Gerenciar produtos
        </Link>
      </CabecalhoPagina>
      <Form className="painel filtros" method="get" key={filtros.toString()}>
        <label>
          Buscar produto
          <input
            className="form-control"
            type="search"
            name="q"
            defaultValue={busca}
            placeholder="Nome do produto"
          />
        </label>
        <label>
          Categoria
          <select className="form-select" name="categoria" defaultValue={categoria}>
            <option value="">Todas</option>
            {categorias.map((item) => (
              <option key={item}>{item}</option>
            ))}
          </select>
        </label>
        <label>
          Faixa de preço
          <select className="form-select" name="preco" defaultValue={faixa}>
            <option value="">Todas</option>
            {faixas.map((item) => (
              <option key={item.valor} value={item.valor}>
                {item.rotulo}
              </option>
            ))}
          </select>
        </label>
        <div className="acoes">
          <button className="btn btn-vex" type="submit">
            Filtrar
          </button>
          {(busca || categoria || faixa) && (
            <Link className="link-painel" to="/catalogo">
              Limpar
            </Link>
          )}
        </div>
      </Form>
      <p className="resultado-filtros" role="status">
        {resultados.length} {resultados.length === 1 ? 'produto' : 'produtos'}
      </p>
      {resultados.length ? (
        <div className="grade-produtos">
          {resultados.map((produto) => (
            <article className="painel cartao-produto" key={produto.id}>
              <FotoProduto produto={produto} />
              <div className="caixa">
                <p className="rotulo">{produto.categoria}</p>
                <h2>
                  <Link to={'/catalogo/' + produto.id}>{produto.nome}</Link>
                </h2>
                <div className="produto-preco">
                  <strong>{formatarMoeda(produto.preco)}</strong>
                  <span className={'situacao ' + (produto.estoque ? 'situacao-pago' : '')}>
                    {produto.estoque ? 'Em estoque' : 'Esgotado'}
                  </span>
                </div>
              </div>
            </article>
          ))}
        </div>
      ) : (
        <p className="painel mensagem">Nenhum produto corresponde aos filtros.</p>
      )}
    </section>
  );
}

export function DetalheProduto() {
  const produto = useLoaderData();
  return (
    <section>
      <Link className="link-voltar" to="/catalogo">
        <i className="bi bi-arrow-left" aria-hidden="true" /> Catálogo
      </Link>
      <div className="detalhe-produto">
        <div className="painel">
          <FotoProduto produto={produto} prioridade />
        </div>
        <div className="painel caixa compra-produto">
          <p className="rotulo">
            {produto.categoria} · {produto.codigo}
          </p>
          <h1>{produto.nome}</h1>
          {produto.descricao && <p>{produto.descricao}</p>}
          <strong className="preco-detalhe">{formatarMoeda(produto.preco)}</strong>
          <p role="status">{produto.estoque ? produto.estoque + ' em estoque' : 'Produto esgotado'}</p>
          {produto.estoque > 0 && <AdicionarAoCarrinho produto={produto} />}
        </div>
      </div>
    </section>
  );
}
