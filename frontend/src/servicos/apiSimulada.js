import { converterPreco, ErroDados, validarCliente } from './dados.js';
import { definirQuantidade, resumirCarrinho } from './carrinho.js';
import { mudarSituacao, registrarCompra } from './pedidos.js';

const chaveDados = 'vex-loja-v1';

const iniciais = {
  produtos: [
    {
      id: 1,
      codigo: 'TEC-001',
      nome: 'Teclado mecânico',
      categoria: 'Teclados',
      preco: 18990,
      estoque: 12,
      ativo: true,
      imagem: 'produto-teclado.jpg',
      descricao: 'Teclado compacto com teclas táteis e conexão USB-C.',
    },
    {
      id: 2,
      codigo: 'MOU-002',
      nome: 'Mouse sem fio',
      categoria: 'Mouses',
      preco: 7990,
      estoque: 8,
      ativo: true,
      imagem: 'produto-mouse.jpg',
      descricao: 'Mouse compacto com conexão sem fio e receptor USB.',
    },
    {
      id: 3,
      codigo: 'FON-003',
      nome: 'Fone USB-C',
      categoria: 'Áudio',
      preco: 12990,
      estoque: 0,
      ativo: true,
      imagem: 'produto-fone.jpg',
      descricao: 'Fone intra-auricular com microfone e conector USB-C.',
    },
  ],
  clientes: [
    {
      id: 1,
      nome: 'Ana Costa',
      email: 'ana@example.com',
      cpf: '52998224725',
      telefone: '16988880001',
      cep: '13560001',
      endereco: 'Rua das Flores, 20',
    },
    {
      id: 2,
      nome: 'Caio Lima',
      email: 'caio@example.com',
      cpf: '11144477735',
      telefone: '16988880002',
      cep: '13560002',
      endereco: 'Rua São Carlos, 85',
    },
  ],
  pedidos: [
    {
      id: 1,
      numero: 'PED-2026-00001',
      cliente: 'Ana Costa',
      total: 18990,
      situacao: 'PAGO',
      pagamento: 'PIX',
      data: '2026-11-28T18:20:00.000Z',
      endereco: { linha: 'Rua das Flores, 20', cep: '13560001' },
      itens: [{ produtoId: 1, nome: 'Teclado mecânico', quantidade: 1, preco: 18990, subtotal: 18990 }],
      historico: [
        { situacao: 'PENDENTE', data: '2026-11-28T18:20:00.000Z' },
        { situacao: 'PAGO', data: '2026-11-28T18:22:00.000Z' },
      ],
    },
    {
      id: 2,
      numero: 'PED-2026-00002',
      cliente: 'Caio Lima',
      total: 7990,
      situacao: 'PENDENTE',
      pagamento: 'BOLETO',
      data: '2026-11-29T13:05:00.000Z',
      endereco: { linha: 'Rua São Carlos, 85', cep: '13560002' },
      itens: [{ produtoId: 2, nome: 'Mouse sem fio', quantidade: 1, preco: 7990, subtotal: 7990 }],
      historico: [{ situacao: 'PENDENTE', data: '2026-11-29T13:05:00.000Z' }],
    },
  ],
  carrinho: [],
};

export function criarApi(armazenamento) {
  const persistencia = () => armazenamento ?? globalThis.localStorage;
  const ler = () => {
    const salvo = persistencia().getItem(chaveDados);
    if (!salvo) return structuredClone(iniciais);
    const dados = JSON.parse(salvo);
    dados.clientes = dados.clientes.map((cliente) =>
      cliente.cpf ? cliente : { ...iniciais.clientes.find((item) => item.id === cliente.id), ...cliente },
    );
    dados.pedidos = dados.pedidos.map((pedido) =>
      pedido.historico ? pedido : (iniciais.pedidos.find((item) => item.id === pedido.id) ?? pedido),
    );
    return dados;
  };
  const salvar = (dados) => persistencia().setItem(chaveDados, JSON.stringify(dados));
  const alterar = (acao) => {
    const escrever = () => {
      const dados = ler();
      const resultado = acao(dados);
      salvar(dados);
      return resultado;
    };
    const travas = !armazenamento && globalThis.navigator?.locks;
    return travas ? travas.request(chaveDados, escrever) : escrever();
  };
  const ativos = (dados) => dados.produtos.filter((produto) => produto.ativo);
  const proximoId = (registros) => registros.reduce((maior, registro) => Math.max(maior, registro.id), 0) + 1;

  return {
    async listarProdutos() {
      return ativos(ler());
    },
    async listarClientes() {
      return ler().clientes;
    },
    async buscarCliente(id) {
      return ler().clientes.find((cliente) => cliente.id === Number(id));
    },
    async listarPedidos() {
      return ler().pedidos.toReversed();
    },
    async buscarPedido(id) {
      return ler().pedidos.find((pedido) => pedido.id === Number(id));
    },
    async buscarProduto(id) {
      return ativos(ler()).find((produto) => produto.id === Number(id));
    },
    async lerCarrinho() {
      return resumirCarrinho(ler());
    },

    async adicionarAoCarrinho(id, quantidade) {
      return alterar((dados) => definirQuantidade(dados, id, quantidade, true));
    },

    async atualizarCarrinho(id, quantidade) {
      return alterar((dados) => definirQuantidade(dados, id, quantidade));
    },

    async removerDoCarrinho(id) {
      return alterar((dados) => {
        dados.carrinho = dados.carrinho.filter((item) => item.produtoId !== Number(id));
      });
    },

    async finalizarCompra(entrada) {
      return alterar((dados) => registrarCompra(dados, entrada, proximoId(dados.pedidos)));
    },

    async atualizarSituacaoPedido(id, situacao) {
      return alterar((dados) => mudarSituacao(dados, id, situacao));
    },

    async salvarProduto(entrada, id) {
      return alterar((dados) => {
        const produto = id == null ? undefined : ativos(dados).find((item) => item.id === Number(id));
        if (id != null && !produto) throw new ErroDados('Produto indisponível para edição.');

        const codigo = String(entrada.codigo ?? '')
          .trim()
          .toUpperCase();
        const nome = String(entrada.nome ?? '').trim();
        const categoria = String(entrada.categoria ?? '').trim();
        const descricao = String(entrada.descricao ?? '').trim();
        if (!codigo || !nome || !categoria) throw new ErroDados('Preencha o código, o nome e a categoria.');
        if (dados.produtos.some((item) => item.codigo === codigo && item.id !== produto?.id)) {
          throw new ErroDados('Já existe um produto com esse código.');
        }
        const preco = converterPreco(entrada.preco);
        const saldo = String(entrada.estoque ?? '').trim();
        if (!/^\d+$/.test(saldo) || !Number.isSafeInteger(Number(saldo))) {
          throw new ErroDados('Informe um estoque inteiro não negativo.');
        }
        let estoque = Number(saldo);
        if (produto) {
          const anterior = Number(entrada.estoqueOriginal);
          if (
            !Number.isSafeInteger(anterior) ||
            entrada.estoqueOriginal == null ||
            entrada.estoqueOriginal === ''
          ) {
            throw new ErroDados('Reabra a edição para carregar o estoque atual.');
          }
          if (estoque === anterior) estoque = produto.estoque;
          else if (anterior !== produto.estoque) {
            throw new ErroDados('O estoque mudou. Reabra a edição antes de ajustá-lo.');
          }
        }
        const registro = {
          ...produto,
          id: produto?.id ?? proximoId(dados.produtos),
          codigo,
          nome,
          categoria,
          descricao,
          preco,
          estoque,
          ativo: true,
        };
        dados.produtos = produto
          ? dados.produtos.map((item) => (item.id === produto.id ? registro : item))
          : [...dados.produtos, registro];
        return registro;
      });
    },

    async inativarProduto(id) {
      return alterar((dados) => {
        const produto = ativos(dados).find((item) => item.id === Number(id));
        if (!produto) throw new ErroDados('Produto indisponível.');
        produto.ativo = false;
      });
    },

    async salvarCliente(entrada, id) {
      return alterar((dados) => {
        const cliente = dados.clientes.find((item) => item.id === Number(id));
        if (id != null && !cliente) throw new ErroDados('Cliente indisponível para edição.');
        const cadastro = validarCliente(entrada, cliente?.cpf);
        if (dados.clientes.some((item) => item.cpf === cadastro.cpf && item.id !== cliente?.id)) {
          throw new ErroDados('Já existe um cliente com esse CPF.');
        }
        const registro = { ...cadastro, id: cliente?.id ?? proximoId(dados.clientes) };
        dados.clientes = cliente
          ? dados.clientes.map((item) => (item.id === cliente.id ? registro : item))
          : [...dados.clientes, registro];
        return registro;
      });
    },
  };
}

export const api = criarApi();
