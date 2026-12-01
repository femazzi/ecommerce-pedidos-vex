import assert from 'node:assert/strict';
import test from 'node:test';
import { criarApi } from '../src/servicos/apiSimulada.js';

test('cadastro valida CPF, e-mail, CEP e telefone e preserva o CPF na edição', async () => {
  const dados = new Map();
  const api = criarApi({
    getItem: (chave) => dados.get(chave),
    setItem: (chave, valor) => dados.set(chave, valor),
  });
  const entrada = {
    nome: 'Lia Souza',
    cpf: '123.456.789-09',
    email: 'lia@example.com',
    telefone: '(16) 98888-6543',
    cep: '13560-001',
    endereco: 'Rua das Flores, 30',
  };
  for (const [campo, valor, esperado] of [
    ['cpf', '111.111.111-11', /CPF/],
    ['email', 'lia@', /e-mail/],
    ['cep', '1234', /CEP/],
    ['telefone', '16 abc', /telefone/i],
  ]) {
    await assert.rejects(api.salvarCliente({ ...entrada, [campo]: valor }), esperado);
  }
  const cliente = await api.salvarCliente(entrada);
  assert.equal(cliente.cpf, '12345678909');
  assert.equal(cliente.cep, '13560001');
  assert.equal(cliente.telefone, '16988886543');
  await assert.rejects(api.salvarCliente(entrada), /CPF/);
  await api.salvarCliente({ ...entrada, cpf: '111.444.777-35', nome: 'Lia Santos' }, cliente.id);
  assert.equal((await api.buscarCliente(cliente.id)).nome, 'Lia Santos');
  assert.equal((await api.buscarCliente(cliente.id)).cpf, '12345678909');
});
