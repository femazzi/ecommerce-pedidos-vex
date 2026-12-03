import { definirQuantidade, resumirCarrinho } from './carrinho.js';
import { converterPreco, ErroDados, validarCliente } from './dados.js';

const chaveCarrinho = 'vex-carrinho-api-v1';
const imagens = new Map([
  ['TEC-001', 'produto-teclado.jpg'],
  ['MOU-002', 'produto-mouse.jpg'],
  ['FON-003', 'produto-fone.jpg'],
]);

const emCentavos = (valor) => Math.round(Number(valor) * 100);

function produtoDaApi(produto) {
  return {
    ...produto,
    preco: emCentavos(produto.preco),
    ativo: true,
    imagem: imagens.get(produto.codigo),
  };
}

function pedidoDaApi(pedido) {
  const situacao = pedido.situacao === 'ABERTO' ? 'PENDENTE' : pedido.situacao;
  return {
    ...pedido,
    cliente: pedido.clienteNome,
    situacao,
    data: pedido.criadoEm,
    pagamento: pedido.metodoPagamento === 'CARTAO_CREDITO' ? 'CARTAO' : pedido.metodoPagamento,
    historico: [{ situacao, data: pedido.criadoEm }],
    total: emCentavos(pedido.total),
    itens: pedido.itens.map((item) => ({
      ...item,
      preco: emCentavos(item.precoUnitario),
      subtotal: emCentavos(item.subtotal),
    })),
  };
}

export function criarApiRest(rede = globalThis.fetch, armazenamento = globalThis.localStorage) {
  async function requisitar(caminho, method = 'GET', corpo) {
    let resposta;
    try {
      resposta = await rede('/api' + caminho, {
        method,
        ...(corpo && { headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(corpo) }),
      });
    } catch {
      throw new ErroDados('A API está indisponível. Confira a conexão e tente novamente.');
    }
    if (resposta.status === 204) return;
    const dados = await resposta.json().catch(() => null);
    if (!resposta.ok || dados === null) {
      const erro = new ErroDados(dados?.mensagem ?? 'Não foi possível carregar os dados da API.');
      erro.status = resposta.status;
      throw erro;
    }
    return dados;
  }

  async function consultar(caminho) {
    try {
      return await requisitar(caminho);
    } catch (erro) {
      if (erro.status !== 404) throw erro;
      return undefined;
    }
  }

  const listarProdutos = async () => (await requisitar('/produtos')).map(produtoDaApi);
  const lerItens = () => JSON.parse(armazenamento.getItem(chaveCarrinho) ?? '[]');
  const gravarItens = (itens) => armazenamento.setItem(chaveCarrinho, JSON.stringify(itens));
  const carregarCarrinho = async () => ({ produtos: await listarProdutos(), carrinho: lerItens() });

  async function alterarCarrinho(alterar) {
    const executar = async () => {
      const dados = await carregarCarrinho();
      alterar(dados);
      gravarItens(dados.carrinho);
    };
    const travas = globalThis.navigator?.locks;
    return travas ? travas.request(chaveCarrinho, executar) : executar();
  }

  return {
    comCheckout: false,
    listarProdutos,
    async buscarProduto(id) {
      const produto = await consultar('/produtos/' + id);
      return produto && produtoDaApi(produto);
    },
    async salvarProduto(entrada, id) {
      const nome = String(entrada.nome ?? '').trim();
      const codigo = String(entrada.codigo ?? '')
        .trim()
        .toUpperCase();
      const categoria = String(entrada.categoria ?? '').trim();
      if (!codigo || !nome || !categoria) throw new ErroDados('Preencha o código, o nome e a categoria.');
      const saldo = String(entrada.estoque ?? '').trim();
      const estoque = Number(saldo);
      if (!/^\d+$/.test(saldo) || estoque > 2147483647) {
        throw new ErroDados('Informe um estoque inteiro não negativo.');
      }
      const precoInformado = String(entrada.preco ?? '')
        .trim()
        .replace(',', '.');
      const preco =
        id != null && entrada.precoOriginal === precoInformado && precoInformado
          ? entrada.precoOriginal
          : (converterPreco(precoInformado) / 100).toFixed(2);
      const ficha = { nome, descricao: String(entrada.descricao ?? '').trim(), categoria, preco };
      if (id == null) return requisitar('/produtos', 'POST', { ...ficha, codigo, estoque });
      const saldoOriginal = String(entrada.estoqueOriginal ?? '').trim();
      if (!/^\d+$/.test(saldoOriginal) || Number(saldoOriginal) > 2147483647) {
        throw new ErroDados('Reabra a edição para carregar o estoque atual.');
      }
      const estoqueEsperado = Number(saldoOriginal);
      if (estoque !== estoqueEsperado) Object.assign(ficha, { estoqueEsperado, estoque });
      return requisitar('/produtos/' + id, 'PUT', ficha);
    },
    inativarProduto: (id) => requisitar('/produtos/' + id, 'DELETE'),
    listarClientes: () => requisitar('/clientes'),
    buscarCliente: (id) => consultar('/clientes/' + id),
    salvarCliente(entrada, id) {
      const cliente = validarCliente(entrada);
      return id == null
        ? requisitar('/clientes', 'POST', cliente)
        : requisitar('/clientes/' + id, 'PUT', cliente);
    },
    excluirCliente: (id) => requisitar('/clientes/' + id, 'DELETE'),
    async listarPedidos() {
      return (await requisitar('/pedidos')).map(pedidoDaApi);
    },
    async buscarPedido(id) {
      const pedido = await consultar('/pedidos/' + id);
      return pedido && pedidoDaApi(pedido);
    },
    async lerCarrinho() {
      const carrinho = lerItens();
      return resumirCarrinho({ carrinho, produtos: carrinho.length ? await listarProdutos() : [] });
    },
    adicionarAoCarrinho: (id, quantidade) =>
      alterarCarrinho((dados) => definirQuantidade(dados, id, quantidade, true)),
    atualizarCarrinho: (id, quantidade) =>
      alterarCarrinho((dados) => definirQuantidade(dados, id, quantidade)),
    removerDoCarrinho: (id) =>
      alterarCarrinho((dados) => {
        dados.carrinho = dados.carrinho.filter((item) => item.produtoId !== Number(id));
      }),
  };
}
