import assert from 'node:assert/strict';
import test from 'node:test';
import { criarApi } from '../src/servicos/apiSimulada.js';
import { resumirCarrinho } from '../src/servicos/carrinho.js';

test('arredonda o total do carrinho depois de somar os preços exatos', () => {
  const produtos = [1, 2].map((id) => ({ id, preco: 1001, precoExato: '10.005', estoque: 1, ativo: true }));
  const carrinho = produtos.map(({ id }) => ({ produtoId: id, quantidade: 1 }));
  const resumo = resumirCarrinho({ produtos, carrinho });
  assert.deepEqual(
    resumo.itens.map(({ subtotal }) => subtotal),
    [1001, 1001],
  );
  assert.equal(resumo.total, 2001);
});

test('carrinho persiste quantidades, evita excesso e sinaliza produto indisponível', async () => {
  const dados = new Map();
  const armazenamento = {
    getItem: (chave) => dados.get(chave),
    setItem: (chave, valor) => dados.set(chave, valor),
  };
  const api = criarApi(armazenamento);
  await api.adicionarAoCarrinho(1, 2);
  await api.adicionarAoCarrinho(1, 1);
  await assert.rejects(api.adicionarAoCarrinho(1, 10), /estoque/i);
  await assert.rejects(api.adicionarAoCarrinho(3, 1), /estoque/i);
  await assert.rejects(api.atualizarCarrinho(1, '2.5'), /quantidade/i);
  const outra = criarApi(armazenamento);
  assert.equal((await outra.lerCarrinho()).total, 56970);
  await outra.atualizarCarrinho(1, 2);
  assert.equal((await api.lerCarrinho()).quantidade, 2);
  await api.inativarProduto(1);
  assert.equal((await api.lerCarrinho()).itens[0].disponivel, false);
  await outra.removerDoCarrinho(1);
  assert.deepEqual((await api.lerCarrinho()).itens, []);
});
