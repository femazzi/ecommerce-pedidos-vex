import { useLoaderData } from 'react-router-dom';

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export const colunasProdutos = [
  { campo: 'nome', titulo: 'Produto' },
  { campo: 'codigo', titulo: 'Código' },
  { campo: 'preco', titulo: 'Preço', formatar: valor => moeda.format(valor) },
  { campo: 'estoque', titulo: 'Estoque' },
];

export const colunasClientes = [
  { campo: 'nome', titulo: 'Nome' },
  { campo: 'email', titulo: 'E-mail' },
];

export const colunasPedidos = [
  { campo: 'numero', titulo: 'Pedido' },
  { campo: 'cliente', titulo: 'Cliente' },
  { campo: 'total', titulo: 'Total', formatar: valor => moeda.format(valor) },
  {
    campo: 'situacao',
    titulo: 'Situação',
    formatar: valor => (
      <span className={valor === 'PAGO' ? 'situacao situacao-pago' : 'situacao'}>
        {valor === 'PAGO' ? 'Pago' : 'Aberto'}
      </span>
    ),
  },
];

export function Listagem({ titulo, mensagem, colunas }) {
  const registros = useLoaderData();

  return (
    <section>
      <div className="cabecalho-pagina">
        <h1>{titulo}</h1>
        <span>{registros.length} {registros.length === 1 ? 'registro' : 'registros'}</span>
      </div>
      <div className="painel">
        <TabelaRegistros titulo={titulo} mensagem={mensagem} colunas={colunas} registros={registros} />
      </div>
    </section>
  );
}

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
            {colunas.map(({ campo, titulo: rotulo }) => <th key={campo} scope="col">{rotulo}</th>)}
          </tr>
        </thead>
        <tbody>
          {registros.map(registro => (
            <tr key={registro.id}>
              {colunas.map(({ campo, formatar }) => (
                <td key={campo}>{formatar ? formatar(registro[campo]) : registro[campo]}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
