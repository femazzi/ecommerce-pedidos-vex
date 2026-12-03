import { resumirCarrinho } from './carrinho.js';
import { ErroDados, normalizarCep } from './dados.js';

export const rotulosPagamento = {
  PIX: 'Pix',
  CARTAO: 'Cartão de crédito',
  BOLETO: 'Boleto',
};

export const rotulosSituacao = {
  PENDENTE: 'Pendente',
  PAGO: 'Pago',
  ENVIADO: 'Enviado',
  ENTREGUE: 'Entregue',
  CANCELADO: 'Cancelado',
};

export const transicoesPedido = {
  PENDENTE: ['PAGO', 'CANCELADO'],
  PAGO: ['ENVIADO'],
  ENVIADO: ['ENTREGUE'],
  ENTREGUE: [],
  CANCELADO: [],
};

export function registrarCompra(dados, entrada, id) {
  const cliente = dados.clientes.find((item) => item.id === Number(entrada.clienteId));
  if (!cliente) throw new ErroDados('Selecione um cliente cadastrado.');
  const carrinho = resumirCarrinho(dados);
  if (!carrinho.apto)
    throw new ErroDados('Revise o carrinho. Existe item indisponível ou o carrinho está vazio.');
  if (entrada.revisao !== carrinho.revisao)
    throw new ErroDados('O carrinho mudou. Volte ao carrinho para revisar itens e preços.');
  if (!Object.hasOwn(rotulosPagamento, entrada.pagamento))
    throw new ErroDados('Selecione uma forma de pagamento.');
  const endereco = obterEndereco(cliente, entrada);
  if (entrada.resultado === 'RECUSADO') {
    throw new ErroDados('O pagamento foi recusado. Seus itens continuam no carrinho.');
  }
  if (!['APROVADO', 'PENDENTE'].includes(entrada.resultado))
    throw new ErroDados('Selecione um resultado da simulação.');

  const agora = new Date();
  const data = agora.toISOString();
  const situacao = entrada.resultado === 'APROVADO' ? 'PAGO' : 'PENDENTE';
  const historico = [{ situacao: 'PENDENTE', data }];
  if (situacao === 'PAGO') historico.push({ situacao, data });
  const itens = carrinho.itens.map(({ produto, produtoId, quantidade, subtotal }) => {
    produto.estoque -= quantidade;
    return { produtoId, nome: produto.nome, quantidade, preco: produto.preco, subtotal };
  });
  const numero = 'PED-' + agora.getFullYear() + '-' + String(id).padStart(5, '0');
  const pedido = {
    id,
    numero,
    cliente: cliente.nome,
    endereco,
    total: carrinho.total,
    situacao,
    pagamento: entrada.pagamento,
    data,
    itens,
    historico,
  };
  dados.pedidos.push(pedido);
  dados.carrinho = [];
  return pedido;
}

export function obterEndereco(cliente, entrada) {
  if (!['cadastro', 'outro'].includes(entrada.enderecoModo))
    throw new ErroDados('Selecione o endereço da compra.');
  const origem = entrada.enderecoModo === 'cadastro' ? cliente : entrada;
  const linha = String(origem.endereco ?? '').trim();
  if (!linha) throw new ErroDados('Informe o endereço com número.');
  return { linha, cep: normalizarCep(origem.cep) };
}

export function mudarSituacao(dados, pedidoId, situacao) {
  const pedido = dados.pedidos.find((item) => item.id === Number(pedidoId));
  if (!pedido) throw new ErroDados('Pedido não encontrado.');
  if (!transicoesPedido[pedido.situacao].includes(situacao))
    throw new ErroDados('A mudança de situação não é permitida.');
  if (situacao === 'CANCELADO') {
    for (const item of pedido.itens) {
      const produto = dados.produtos.find((produto) => produto.id === item.produtoId);
      if (produto) {
        const saldo = produto.estoque + item.quantidade;
        if (!Number.isSafeInteger(saldo))
          throw new ErroDados('O novo saldo de estoque ultrapassa o limite permitido.');
        produto.estoque = saldo;
      }
    }
  }
  pedido.situacao = situacao;
  pedido.historico.push({ situacao, data: new Date().toISOString() });
  return pedido;
}
