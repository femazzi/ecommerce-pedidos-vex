const produtos = [
  { id: 1, codigo: 'TEC-001', nome: 'Teclado mecânico', preco: 189.90, estoque: 12 },
  { id: 2, codigo: 'MOU-002', nome: 'Mouse sem fio', preco: 79.90, estoque: 8 },
  { id: 3, codigo: 'FON-003', nome: 'Fone USB-C', preco: 129.90, estoque: 0 },
];

const clientes = [
  { id: 1, nome: 'Ana Costa', email: 'ana@example.com' },
  { id: 2, nome: 'Caio Lima', email: 'caio@example.com' },
];

const pedidos = [
  { id: 1, numero: 'PED-2026-00001', cliente: 'Ana Costa', total: 189.90, situacao: 'PAGO' },
  { id: 2, numero: 'PED-2026-00002', cliente: 'Caio Lima', total: 79.90, situacao: 'ABERTO' },
];

export const api = {
  async listarProdutos() { return structuredClone(produtos); },
  async listarClientes() { return structuredClone(clientes); },
  async listarPedidos() { return structuredClone(pedidos); },
};
