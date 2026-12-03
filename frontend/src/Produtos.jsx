import { Form, Link, useActionData, useLoaderData, useNavigation, useSearchParams } from 'react-router-dom';
import { colunasProdutos, TabelaRegistros } from './Listagem.jsx';
import { AvisoFormulario, CabecalhoPagina } from './componentes.jsx';

const colunas = [
  ...colunasProdutos,
  {
    campo: 'acoes',
    titulo: 'Ações',
    formatar: (_, produto) => (
      <div className="acoes acoes-tabela">
        <Link
          className="link-painel"
          to={'/produtos/' + produto.id + '/editar'}
          aria-label={'Editar ' + produto.nome}
        >
          Editar
        </Link>
        <Link
          className="link-painel"
          to={'/produtos/' + produto.id + '/excluir'}
          aria-label={'Excluir ' + produto.nome}
        >
          Excluir
        </Link>
      </div>
    ),
  },
];

export function Produtos() {
  const produtos = useLoaderData();
  const [filtros] = useSearchParams();
  const semEstoque = filtros.get('estoque') === 'zerado';
  const registros = semEstoque ? produtos.filter((produto) => produto.estoque === 0) : produtos;
  return (
    <section>
      <CabecalhoPagina titulo="Produtos" descricao="Cadastro, preços e estoque da loja.">
        <Link className="btn btn-vex" to="/produtos/novo">
          <i className="bi bi-plus-lg" aria-hidden="true" /> Novo produto
        </Link>
      </CabecalhoPagina>
      <div className="painel">
        {semEstoque && (
          <header className="painel-cabecalho">
            <h2>Produtos sem estoque</h2>
            <Link className="link-painel" to="/produtos">
              Limpar filtro
            </Link>
          </header>
        )}
        <TabelaRegistros
          titulo="Produtos cadastrados"
          mensagem={semEstoque ? 'Nenhum produto sem estoque.' : 'Nenhum produto cadastrado.'}
          colunas={colunas}
          registros={registros}
        />
      </div>
    </section>
  );
}

export function FormProduto() {
  const produto = useLoaderData();
  const retorno = useActionData();
  const enviando = useNavigation().state === 'submitting';
  return (
    <section>
      <CabecalhoPagina titulo={produto ? 'Editar produto' : 'Novo produto'} />
      <Form method="post" className="painel caixa formulario">
        <AvisoFormulario erro={retorno?.erro} />
        {produto && <input type="hidden" name="estoqueOriginal" value={produto.estoque} />}
        {produto?.precoExato && <input type="hidden" name="precoOriginal" value={produto.precoExato} />}
        <div className="grade-formulario">
          <label>
            Nome
            <input
              className="form-control"
              name="nome"
              required
              maxLength={120}
              defaultValue={produto?.nome}
            />
          </label>
          <label>
            Código
            <input
              className="form-control"
              name="codigo"
              required
              maxLength={32}
              defaultValue={produto?.codigo}
              readOnly={Boolean(produto)}
            />
          </label>
          <label>
            Categoria
            <input
              className="form-control"
              name="categoria"
              required
              maxLength={50}
              defaultValue={produto?.categoria}
            />
          </label>
          <label>
            Preço (R$)
            <input
              className="form-control"
              name="preco"
              required
              inputMode="decimal"
              defaultValue={
                produto ? (produto.precoExato ?? (produto.preco / 100).toFixed(2)).replace('.', ',') : ''
              }
            />
          </label>
          <label>
            Estoque
            <input
              className="form-control"
              name="estoque"
              type="number"
              min="0"
              step="1"
              required
              defaultValue={produto?.estoque ?? 0}
            />
          </label>
        </div>
        <label>
          Descrição
          <textarea
            className="form-control"
            name="descricao"
            maxLength={600}
            rows={3}
            defaultValue={produto?.descricao}
          />
        </label>
        <div className="acoes">
          <button className="btn btn-vex" type="submit" disabled={enviando}>
            {enviando ? 'Salvando…' : 'Salvar produto'}
          </button>
          <Link className="btn btn-outline-secondary" to="/produtos">
            Cancelar
          </Link>
        </div>
      </Form>
    </section>
  );
}

export function ExcluirProduto() {
  const produto = useLoaderData();
  const retorno = useActionData();
  const enviando = useNavigation().state === 'submitting';
  return (
    <section>
      <CabecalhoPagina titulo="Excluir produto" />
      <Form method="post" className="painel caixa formulario">
        <AvisoFormulario erro={retorno?.erro} />
        <p>
          <strong>{produto.nome}</strong> deixará de aparecer no catálogo. Os pedidos anteriores preservam
          seus dados.
        </p>
        <div className="acoes">
          <Link className="btn btn-outline-secondary" to="/produtos">
            Cancelar
          </Link>
          <button className="btn btn-danger" type="submit" disabled={enviando}>
            {enviando ? 'Excluindo…' : 'Confirmar exclusão'}
          </button>
        </div>
      </Form>
    </section>
  );
}
