import { Link } from 'react-router-dom';
import { SituacaoPedido } from './componentes.jsx';
import { formatarMoeda } from './servicos/dados.js';

export const colunasProdutos = [
  { campo: 'nome', titulo: 'Produto' },
  { campo: 'codigo', titulo: 'Código' },
  { campo: 'preco', titulo: 'Preço', formatar: formatarMoeda },
  { campo: 'estoque', titulo: 'Estoque' },
];

export const colunasPedidos = [
  {
    campo: 'numero',
    titulo: 'Pedido',
    formatar: (numero, pedido) => (
      <Link className="link-painel" to={'/pedidos/' + pedido.id}>
        {numero}
      </Link>
    ),
  },
  { campo: 'cliente', titulo: 'Cliente' },
  { campo: 'total', titulo: 'Total', formatar: formatarMoeda },
  {
    campo: 'situacao',
    titulo: 'Situação',
    formatar: (valor) => <SituacaoPedido situacao={valor} />,
  },
];

export function TabelaRegistros({ titulo, mensagem, colunas, registros }) {
  if (registros.length === 0) {
    return <p className="mensagem">{mensagem}</p>;
  }

  return (
    <div className="table-responsive" role="region" aria-label={titulo} tabIndex={0}>
      <table className="table tabela">
        <caption className="visually-hidden">{titulo}</caption>
        <thead>
          <tr>
            {colunas.map(({ campo, titulo: rotulo }) => (
              <th key={campo} scope="col">
                {rotulo}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {registros.map((registro) => (
            <tr key={registro.id}>
              {colunas.map(({ campo, formatar }) => (
                <td key={campo}>{formatar ? formatar(registro[campo], registro) : registro[campo]}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
