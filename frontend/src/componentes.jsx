export function CabecalhoPagina({ titulo, descricao, children }) {
  return (
    <header className="cabecalho-pagina">
      <div>
        <h1>{titulo}</h1>
        {descricao && <p className="descricao-pagina">{descricao}</p>}
      </div>
      {children && <div className="acoes">{children}</div>}
    </header>
  );
}

export function FotoProduto({ produto, prioridade = false }) {
  return produto.imagem ? (
    <img
      className="foto-produto"
      src={import.meta.env.BASE_URL + produto.imagem}
      alt={produto.nome}
      width={760}
      height={570}
      loading={prioridade ? 'eager' : 'lazy'}
    />
  ) : (
    <div className="foto-produto foto-indisponivel" role="img" aria-label="Produto sem foto">
      <i className="bi bi-box-seam" aria-hidden="true" />
    </div>
  );
}

export function AvisoFormulario({ erro }) {
  return erro ? (
    <p className="alert alert-danger" role="alert">
      {erro}
    </p>
  ) : null;
}
import { rotulosSituacao } from './servicos/pedidos.js';

export function SituacaoPedido({ situacao }) {
  return <span className={'situacao situacao-' + situacao.toLowerCase()}>{rotulosSituacao[situacao]}</span>;
}
