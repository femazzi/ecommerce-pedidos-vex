import assert from 'node:assert/strict';
import test from 'node:test';
import { criarApi } from '../src/servicos/apiSimulada.js';

test('catálogo valida código, persiste edições e oculta produtos inativados', async () => {
  const dados = new Map();
  const armazenamento = {
    getItem: (chave) => dados.get(chave),
    setItem: (chave, valor) => dados.set(chave, valor),
  };
  const api = criarApi(armazenamento);
  const entrada = {
    codigo: 'hub-004',
    nome: 'Hub USB-C',
    categoria: 'Conectividade',
    preco: '119,90',
    estoque: '4',
  };
  const novo = await api.salvarProduto(entrada);
  assert.equal(novo.preco, 11990);
  await assert.rejects(api.salvarProduto(entrada), /código/i);
  await assert.rejects(api.salvarProduto({ ...entrada, codigo: 'hub-005', preco: '1.000,123' }), /preço/i);

  const recarregada = criarApi(armazenamento);
  await recarregada.salvarProduto(
    { ...entrada, nome: 'Hub de mesa', estoque: '3', estoqueOriginal: 4 },
    novo.id,
  );
  assert.equal((await api.buscarProduto(novo.id)).nome, 'Hub de mesa');
  await api.inativarProduto(novo.id);
  assert.equal(await recarregada.buscarProduto(novo.id), undefined);
  assert.ok(!(await api.listarProdutos()).some((produto) => produto.id === novo.id));
});
