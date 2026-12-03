import { useState } from 'react';
import { Form, Link, useActionData, useLoaderData, useNavigation } from 'react-router-dom';
import { AvisoFormulario, CabecalhoPagina } from './componentes.jsx';
import { formatarCep, formatarMoeda } from './servicos/dados.js';
import { rotulosPagamento } from './servicos/pedidos.js';
import { api } from './servicos/api.js';

export function Checkout() {
  const { carrinho, clientes } = useLoaderData();
  const retorno = useActionData();
  const enviando = useNavigation().state !== 'idle';
  const [clienteId, definirCliente] = useState('');
  const [enderecoModo, definirEnderecoModo] = useState('cadastro');
  const cliente = clientes.find((item) => item.id === Number(clienteId));

  return (
    <section>
      <CabecalhoPagina titulo="Checkout">
        <Link className="btn btn-outline-secondary" to="/carrinho">
          Voltar ao carrinho
        </Link>
      </CabecalhoPagina>
      {api.comCheckout === false ? (
        <p className="painel mensagem" role="status">
          O checkout ainda não está disponível neste modo.
        </p>
      ) : !carrinho.apto ? (
        <p className="painel mensagem" role="status">
          Revise o carrinho antes de finalizar a compra.
        </p>
      ) : (
        <div className="colunas-compra">
          <Form method="post" className="painel caixa formulario">
            <input type="hidden" name="revisao" value={carrinho.revisao} />
            <AvisoFormulario erro={retorno?.erro} />
            <fieldset>
              <legend>Entrega</legend>
              <label>
                Cliente
                <select
                  name="clienteId"
                  className="form-select"
                  required
                  value={clienteId}
                  onChange={(evento) => definirCliente(evento.target.value)}
                >
                  <option value="">Selecione um cliente</option>
                  {clientes.map((item) => (
                    <option key={item.id} value={item.id}>
                      {item.nome}
                    </option>
                  ))}
                </select>
              </label>
              {clientes.length === 0 && (
                <Link className="link-painel" to="/clientes/novo">
                  Cadastrar cliente
                </Link>
              )}
              <label>
                Endereço de entrega
                <select
                  name="enderecoModo"
                  className="form-select"
                  value={enderecoModo}
                  onChange={(evento) => definirEnderecoModo(evento.target.value)}
                >
                  <option value="cadastro">Endereço do cadastro</option>
                  <option value="outro">Outro endereço</option>
                </select>
              </label>
              {enderecoModo === 'outro' ? (
                <div className="grade-formulario">
                  <label>
                    Endereço com número
                    <input
                      name="endereco"
                      autoComplete="street-address"
                      className="form-control"
                      required
                      maxLength={180}
                    />
                  </label>
                  <label>
                    CEP
                    <input
                      name="cep"
                      autoComplete="postal-code"
                      inputMode="numeric"
                      className="form-control"
                      required
                      maxLength={9}
                    />
                  </label>
                </div>
              ) : (
                cliente && (
                  <p className="endereco-entrega">
                    {cliente.endereco}
                    {cliente.cep && ' · CEP ' + formatarCep(cliente.cep)}
                  </p>
                )
              )}
            </fieldset>
            <fieldset>
              <legend>Pagamento simulado</legend>
              <div className="grade-formulario">
                <label>
                  Forma de pagamento
                  <select name="pagamento" className="form-select" required defaultValue="">
                    <option value="">Selecione</option>
                    {Object.entries(rotulosPagamento).map(([valor, rotulo]) => (
                      <option key={valor} value={valor}>
                        {rotulo}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Resultado da simulação
                  <select name="resultado" className="form-select" defaultValue="APROVADO">
                    <option value="APROVADO">Aprovado</option>
                    <option value="RECUSADO">Recusado</option>
                    <option value="PENDENTE">Pendente</option>
                  </select>
                </label>
              </div>
              <p className="texto-compacto">Nenhum valor será cobrado.</p>
            </fieldset>
            <div className="acoes">
              <button className="btn btn-vex" type="submit" disabled={enviando}>
                {enviando ? 'Finalizando…' : 'Finalizar compra'}
              </button>
            </div>
          </Form>
          <aside className="painel caixa resumo-compra" aria-label="Resumo do pedido">
            <h2>Seu pedido</h2>
            <ul className="resumo-itens">
              {carrinho.itens.map((item) => (
                <li key={item.produtoId}>
                  <span>
                    {item.quantidade} × {item.produto.nome}
                  </span>
                  <strong>{formatarMoeda(item.subtotal)}</strong>
                </li>
              ))}
            </ul>
            <div className="total-compra">
              <span>Total</span>
              <strong>{formatarMoeda(carrinho.total)}</strong>
            </div>
          </aside>
        </div>
      )}
    </section>
  );
}
