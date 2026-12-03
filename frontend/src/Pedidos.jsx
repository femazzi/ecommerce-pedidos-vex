import { Form, Link, useFetcher, useLoaderData, useSearchParams } from 'react-router-dom';
import { AvisoFormulario, CabecalhoPagina, SituacaoPedido } from './componentes.jsx';
import { colunasPedidos, TabelaRegistros } from './Listagem.jsx';
import { formatarCep, formatarMoeda } from './servicos/dados.js';
import { rotulosPagamento, rotulosSituacao, transicoesPedido } from './servicos/pedidos.js';

const formatoData = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

const acoes = {
  PAGO: 'Confirmar pagamento',
  ENVIADO: 'Marcar como enviado',
  ENTREGUE: 'Marcar como entregue',
  CANCELADO: 'Cancelar pedido pendente',
};

export function Pedidos() {
  const pedidos = useLoaderData();
  const [filtros] = useSearchParams();
  const situacao = filtros.get('situacao') ?? '';
  const registros = situacao ? pedidos.filter((pedido) => pedido.situacao === situacao) : pedidos;
  return (
    <section>
      <CabecalhoPagina titulo="Pedidos" descricao="Acompanhe pagamentos e entregas.">
        <Link className="btn btn-outline-secondary" to="/catalogo">
          Abrir catálogo
        </Link>
      </CabecalhoPagina>
      <Form method="get" className="painel filtro-pedidos" key={situacao}>
        <label>
          Situação{' '}
          <select name="situacao" className="form-select" defaultValue={situacao}>
            <option value="">Todas</option>
            {Object.entries(rotulosSituacao).map(([valor, rotulo]) => (
              <option key={valor} value={valor}>
                {rotulo}
              </option>
            ))}
          </select>
        </label>
        <button className="btn btn-vex" type="submit">
          Filtrar
        </button>
        {situacao && (
          <Link className="link-painel" to="/pedidos">
            Limpar
          </Link>
        )}
      </Form>
      <p role="status" className="resultado-filtros">
        {registros.length} {registros.length === 1 ? 'pedido' : 'pedidos'}
      </p>
      <div className="painel">
        <TabelaRegistros
          titulo="Pedidos da loja"
          mensagem="Nenhum pedido nesta situação."
          colunas={colunasPedidos}
          registros={registros}
        />
      </div>
    </section>
  );
}

export function DetalhePedido() {
  const pedido = useLoaderData();
  const fetcher = useFetcher();
  const [busca] = useSearchParams();
  const etapas = transicoesPedido[pedido.situacao].filter(
    (situacao) => situacao !== 'PAGO' || pedido.pagamento,
  );

  return (
    <section>
      <Link className="link-voltar" to="/pedidos">
        <i className="bi bi-arrow-left" aria-hidden="true" /> Pedidos
      </Link>
      <CabecalhoPagina
        titulo={pedido.numero}
        descricao={'Registrado em ' + formatoData.format(new Date(pedido.data))}
      >
        <SituacaoPedido situacao={pedido.situacao} />
      </CabecalhoPagina>
      {busca.get('compra') === 'registrada' && (
        <p className="alert alert-success aviso-pedido" role="status">
          {pedido.situacao === 'PENDENTE'
            ? 'Pedido registrado. Aguardando confirmação do pagamento.'
            : 'Pedido registrado com sucesso.'}
        </p>
      )}
      <div className="colunas-compra">
        <section className="painel caixa resumo-compra" aria-labelledby="itens-pedido">
          <h2 id="itens-pedido">Itens e entrega</h2>
          <ul className="resumo-itens">
            {pedido.itens.map((item) => (
              <li key={item.id ?? item.produtoId}>
                <span>
                  {item.quantidade} × {item.nome}
                  <small>{formatarMoeda(item.preco)} por unidade</small>
                </span>
                <strong>{formatarMoeda(item.subtotal)}</strong>
              </li>
            ))}
          </ul>
          <div className="total-compra">
            <span>Total</span>
            <strong>{formatarMoeda(pedido.total)}</strong>
          </div>
          <dl className="metadados-pedido">
            <div>
              <dt>Cliente</dt>
              <dd>{pedido.cliente}</dd>
            </div>
            <div>
              <dt>Entrega</dt>
              <dd>
                {pedido.endereco
                  ? pedido.endereco.linha +
                    (pedido.endereco.cep ? ' · CEP ' + formatarCep(pedido.endereco.cep) : '')
                  : 'Endereço não registrado'}
              </dd>
            </div>
            <div>
              <dt>Pagamento simulado</dt>
              <dd>{rotulosPagamento[pedido.pagamento] ?? pedido.pagamento ?? 'Não registrado'}</dd>
            </div>
            {pedido.comprovante && (
              <div>
                <dt>Comprovante</dt>
                <dd className="text-break">{pedido.comprovante}</dd>
              </div>
            )}
          </dl>
        </section>
        <section className="painel caixa resumo-compra" aria-labelledby="andamento-pedido">
          <h2 id="andamento-pedido">Andamento</h2>
          <ol className="linha-tempo">
            {pedido.historico.map((evento, indice) => (
              <li
                key={evento.situacao}
                aria-current={indice === pedido.historico.length - 1 ? 'step' : undefined}
              >
                <strong>{rotulosSituacao[evento.situacao]}</strong>
                {evento.data && (
                  <time dateTime={evento.data}>{formatoData.format(new Date(evento.data))}</time>
                )}
              </li>
            ))}
          </ol>
          {etapas.length > 0 && (
            <fetcher.Form method="post" className="acoes">
              {etapas.map((situacao) => (
                <button
                  type="submit"
                  key={situacao}
                  name="situacao"
                  value={situacao}
                  className={'btn ' + (situacao === 'CANCELADO' ? 'btn-outline-danger' : 'btn-vex')}
                  disabled={fetcher.state !== 'idle'}
                >
                  {acoes[situacao]}
                </button>
              ))}
            </fetcher.Form>
          )}
          <AvisoFormulario erro={fetcher.data?.erro} />
          {fetcher.data?.mensagem && (
            <p className="visually-hidden" role="status">
              {fetcher.data.mensagem}
            </p>
          )}
        </section>
      </div>
    </section>
  );
}
