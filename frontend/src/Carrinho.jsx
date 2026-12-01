import { Link, useFetcher, useLoaderData } from 'react-router-dom';
import { AvisoFormulario, CabecalhoPagina, FotoProduto } from './componentes.jsx';
import { formatarMoeda } from './servicos/dados.js';

export function AdicionarAoCarrinho({ produto }) {
  const fetcher = useFetcher();
  const enviando = fetcher.state !== 'idle';
  return (
    <fetcher.Form action="/carrinho" method="post" className="formulario compra-acoes">
      <input type="hidden" name="acao" value="adicionar" />
      <input type="hidden" name="produtoId" value={produto.id} />
      <div className="acoes">
        <label>
          Quantidade
          <input
            className="form-control quantidade"
            name="quantidade"
            type="number"
            min="1"
            max={Math.min(999, produto.estoque)}
            defaultValue={1}
            required
          />
        </label>
        <button className="btn btn-vex" disabled={enviando} type="submit">
          <i className="bi bi-bag-plus" aria-hidden="true" />{' '}
          {enviando ? 'Adicionando…' : 'Adicionar ao carrinho'}
        </button>
      </div>
      <AvisoFormulario erro={fetcher.data?.erro} />
      {fetcher.data?.mensagem && !enviando && (
        <p role="status" className="alert alert-success">
          {fetcher.data.mensagem} <Link to="/carrinho">Ver carrinho</Link>
        </p>
      )}
    </fetcher.Form>
  );
}

function LinhaCarrinho({ item }) {
  const fetcher = useFetcher();
  const enviando = fetcher.state !== 'idle';
  const produto = item.produto;
  const nome = produto?.nome ?? 'Produto indisponível';
  return (
    <li className="linha-carrinho">
      {produto && <FotoProduto produto={produto} />}
      <div className="linha-carrinho-corpo">
        <h2>
          {produto?.ativo ? (
            <Link className="link-painel" to={'/catalogo/' + item.produtoId}>
              {nome}
            </Link>
          ) : (
            nome
          )}
        </h2>
        <p>{formatarMoeda(produto?.preco ?? 0)} por unidade</p>
        {!item.disponivel && (
          <p className="aviso-estoque">
            {produto?.ativo && produto.estoque > 0
              ? 'Restam ' + produto.estoque + ' unidades. Ajuste a quantidade.'
              : 'Produto indisponível. Remova para continuar.'}
          </p>
        )}
        <fetcher.Form action="/carrinho" method="post" className="formulario">
          <input type="hidden" name="produtoId" value={item.produtoId} />
          <div className="acoes">
            {produto?.ativo && produto.estoque > 0 && (
              <>
                <label>
                  Quantidade
                  <input
                    key={item.quantidade}
                    className="form-control quantidade"
                    name="quantidade"
                    type="number"
                    min="1"
                    max={Math.min(999, produto.estoque)}
                    defaultValue={item.quantidade}
                    required
                    aria-label={'Quantidade de ' + nome}
                  />
                </label>
                <button
                  className="btn btn-outline-secondary"
                  name="acao"
                  value="atualizar"
                  type="submit"
                  disabled={enviando}
                >
                  Atualizar
                </button>
              </>
            )}
            <button
              className="btn btn-link link-painel"
              name="acao"
              value="remover"
              type="submit"
              formNoValidate
              disabled={enviando}
              aria-label={'Remover ' + nome}
            >
              Remover
            </button>
          </div>
          <AvisoFormulario erro={fetcher.data?.erro} />
          {fetcher.data?.mensagem && !enviando && (
            <p className="visually-hidden" role="status">
              {fetcher.data.mensagem}
            </p>
          )}
        </fetcher.Form>
      </div>
      <strong className="subtotal-linha">{formatarMoeda(item.subtotal)}</strong>
    </li>
  );
}

export function Carrinho() {
  const carrinho = useLoaderData();
  return (
    <section>
      <CabecalhoPagina
        titulo="Carrinho"
        descricao={carrinho.quantidade ? carrinho.quantidade + ' unidade(s) adicionada(s)' : undefined}
      >
        <Link className="btn btn-outline-secondary" to="/catalogo">
          Continuar comprando
        </Link>
      </CabecalhoPagina>
      {carrinho.itens.length === 0 ? (
        <p className="painel mensagem">Seu carrinho está vazio.</p>
      ) : (
        <div className="colunas-compra">
          <ul className="painel lista-carrinho">
            {carrinho.itens.map((item) => (
              <LinhaCarrinho key={item.produtoId} item={item} />
            ))}
          </ul>
          <aside className="painel caixa resumo-compra" aria-label="Resumo do carrinho">
            <h2>Resumo</h2>
            <div className="total-compra">
              <span>Total dos produtos</span>
              <strong>{formatarMoeda(carrinho.total)}</strong>
            </div>
            {carrinho.apto ? (
              <Link className="btn btn-vex" to="/checkout">
                Ir para o checkout <i className="bi bi-arrow-right" aria-hidden="true" />
              </Link>
            ) : (
              <p role="status">Revise os itens para continuar.</p>
            )}
          </aside>
        </div>
      )}
    </section>
  );
}
