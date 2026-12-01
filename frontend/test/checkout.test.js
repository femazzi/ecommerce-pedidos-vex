import assert from 'node:assert/strict';
import test from 'node:test';
import { criarApi } from '../src/servicos/apiSimulada.js';

function loja() {
  const dados = new Map();
  return criarApi({
    getItem: (chave) => dados.get(chave),
    setItem: (chave, valor) => dados.set(chave, valor),
  });
}

const dadosCompra = { clienteId: '1', enderecoModo: 'cadastro', pagamento: 'PIX' };

test('recusa preserva carrinho e estoque e aprovação registra os preços da compra', async () => {
  const api = loja();
  await api.adicionarAoCarrinho(1, 2);
  const revisao = (await api.lerCarrinho()).revisao;
  await assert.rejects(api.finalizarCompra({ ...dadosCompra, revisao, resultado: 'RECUSADO' }), /recusado/i);
  assert.equal((await api.lerCarrinho()).quantidade, 2);
  assert.equal((await api.buscarProduto(1)).estoque, 12);
  assert.equal((await api.listarPedidos()).length, 2);

  await assert.rejects(
    api.finalizarCompra({ ...dadosCompra, revisao: 'antiga', resultado: 'APROVADO' }),
    /carrinho mudou/i,
  );
  const pedido = await api.finalizarCompra({ ...dadosCompra, revisao, resultado: 'APROVADO' });
  assert.equal(pedido.situacao, 'PAGO');
  assert.equal(pedido.total, 37980);
  assert.equal((await api.buscarProduto(1)).estoque, 10);
  assert.equal((await api.lerCarrinho()).quantidade, 0);
  await api.atualizarSituacaoPedido(pedido.id, 'ENVIADO');
  await api.atualizarSituacaoPedido(pedido.id, 'ENTREGUE');
  const produto = await api.buscarProduto(1);
  await api.salvarProduto({ ...produto, preco: '220', estoqueOriginal: produto.estoque }, produto.id);
  const historico = await api.buscarPedido(pedido.id);
  assert.equal(historico.itens[0].preco, 18990);
  assert.deepEqual(
    historico.historico.map((item) => item.situacao),
    ['PENDENTE', 'PAGO', 'ENVIADO', 'ENTREGUE'],
  );
});

test('cancelar pedido pendente devolve o estoque uma única vez', async () => {
  const api = loja();
  await api.adicionarAoCarrinho(2, 1);
  const revisao = (await api.lerCarrinho()).revisao;
  await assert.rejects(
    api.finalizarCompra({ ...dadosCompra, clienteId: '99', resultado: 'PENDENTE' }),
    /cliente/i,
  );
  await assert.rejects(
    api.finalizarCompra({ ...dadosCompra, revisao, enderecoModo: 'outro', resultado: 'PENDENTE' }),
    /endereço/i,
  );
  const pedido = await api.finalizarCompra({
    ...dadosCompra,
    revisao,
    pagamento: 'BOLETO',
    resultado: 'PENDENTE',
    enderecoModo: 'outro',
    endereco: 'Av. Paulista, 100',
    cep: '01310-100',
  });
  assert.equal(pedido.endereco.cep, '01310100');
  assert.equal(pedido.situacao, 'PENDENTE');
  assert.equal((await api.buscarProduto(2)).estoque, 7);
  await api.atualizarSituacaoPedido(pedido.id, 'CANCELADO');
  await assert.rejects(api.atualizarSituacaoPedido(pedido.id, 'CANCELADO'), /situação/i);
  assert.equal((await api.buscarProduto(2)).estoque, 8);
});
