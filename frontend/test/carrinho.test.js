import assert from 'node:assert/strict';
import test from 'node:test';
import { criarApi } from '../src/servicos/apiSimulada.js';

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
