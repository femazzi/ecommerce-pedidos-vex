import assert from 'node:assert/strict';
import test from 'node:test';
import { criarApiRest } from '../src/servicos/apiRest.js';

test('recupera checkout confirmado quando a resposta se perde', async () => {
  const armazenamento = new Map();
  const memoria = {
    getItem: (chave) => armazenamento.get(chave),
    setItem: (chave, dados) => armazenamento.set(chave, dados),
    removeItem: (chave) => armazenamento.delete(chave),
  };
  let pedido;
  let checkout;
  let tentativas = 0;
  const api = criarApiRest(async (url, req) => {
    const json = globalThis.Response.json;
    if (url === '/api/produtos') {
      return json([{ id: 1, preco: 12.99, precoExato: '12.99', estoque: pedido ? 0 : 1 }]);
    }
    if (url === '/api/clientes/2') return json({ id: 2, endereco: 'Rua Um, 1', cep: '13560001' });
    if (req.method === 'PUT') {
      tentativas += 1;
      assert.deepEqual(JSON.parse(req.body).itens, [{ produtoId: 1, quantidade: 1, precoEsperado: '12.99' }]);
      checkout = url;
      pedido = { id: 3, situacao: 'PAGO', total: 12.99, totalExato: '12.99', itens: [], historico: [] };
      throw new Error('conexão interrompida após o commit');
    }
    if (url === checkout) return json(pedido);
    throw new Error('Rota inesperada ' + url);
  }, memoria);

  await api.adicionarAoCarrinho(1, 1);
  const { revisao } = await api.lerCarrinho();
  await assert.rejects(
    api.finalizarCompra({
      revisao,
      clienteId: '2',
      enderecoModo: 'cadastro',
      pagamento: 'PIX',
      resultado: 'APROVADO',
    }),
    /API está indisponível/,
  );
  assert.equal((await api.lerCarrinho()).quantidade, 1);
  assert.equal((await api.recuperarCompra()).id, 3);
  assert.equal((await api.lerCarrinho()).quantidade, 0);
  assert.equal(tentativas, 1);
});
