import assert from 'node:assert/strict';
import test from 'node:test';
import { criarApiRest } from '../src/servicos/apiRest.js';

test('mapeia catálogos e envia estoque e ficha do produto na mesma requisição', async () => {
  const produto = {
    id: 7,
    codigo: 'M-7',
    nome: 'Mouse',
    descricao: '',
    categoria: 'Periféricos',
    preco: 30.907,
    precoExato: '30.907',
    estoque: 5,
  };
  const api = criarApiRest(async (url, opcoes) => {
    assert.equal(url, '/api/produtos/7');
    if (opcoes.method === 'PUT') {
      assert.deepEqual(JSON.parse(opcoes.body), {
        nome: 'Mouse de mesa',
        descricao: '',
        categoria: 'Periféricos',
        preco: '30.907',
        estoqueEsperado: 5,
        estoque: 2,
      });
    }
    return globalThis.Response.json(produto);
  });
  const leitura = await api.buscarProduto(7);
  assert.equal(leitura.preco, 3091);
  assert.equal(leitura.precoExato, '30.907');
  await api.salvarProduto(
    {
      codigo: produto.codigo,
      nome: 'Mouse de mesa',
      categoria: 'Periféricos',
      estoqueOriginal: '5',
      estoque: '2',
      preco: '30,907',
      precoOriginal: '30.907',
    },
    7,
  );
});

test('mantém o preço positivo abaixo de um centavo ao editar somente o nome', async () => {
  let precoEnviado;
  const api = criarApiRest(async (_url, opcoes) => {
    precoEnviado = JSON.parse(opcoes.body).preco;
    return globalThis.Response.json({ id: 7 });
  });
  const entrada = {
    nome: 'Nome atualizado',
    codigo: 'M-7',
    categoria: 'Periféricos',
    estoqueOriginal: '5',
    estoque: '5',
    preco: '0,004',
    precoOriginal: '0.004',
  };
  await api.salvarProduto(entrada, 7);
  assert.equal(precoEnviado, '0.004');
  await assert.rejects(api.salvarProduto({ ...entrada, preco: '0,00' }, 7), /maior que zero/);
  await api.salvarProduto({ ...entrada, preco: '1,20' }, 7);
  assert.equal(precoEnviado, '1.20');
});

test('mantém a mensagem de conflito do servidor', async () => {
  const api = criarApiRest(async () =>
    globalThis.Response.json({ mensagem: 'Já existe um cliente com este CPF.' }, { status: 409 }),
  );
  await assert.rejects(api.excluirCliente(7), /cliente com este CPF/);
});
