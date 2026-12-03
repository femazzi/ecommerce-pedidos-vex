import { definirQuantidade, resumirCarrinho } from './carrinho.js';
import { converterPreco, ErroDados, validarCliente } from './dados.js';
import { obterEndereco, rotulosPagamento } from './pedidos.js';
import { arredondarCentavos, lerDecimal } from './moeda.js';

const chaveCarrinho = 'vex-carrinho-api-v1';
const chaveTentativa = 'vex-checkout-api-v1';
const imagens = new Map([
  ['TEC-001', 'produto-teclado.jpg'],
  ['MOU-002', 'produto-mouse.jpg'],
  ['FON-003', 'produto-fone.jpg'],
]);

const emCentavos = (valor) => arredondarCentavos(lerDecimal(valor));

function produtoDaApi(produto) {
  return {
    ...produto,
    preco: emCentavos(produto.precoExato),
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
    historico: pedido.historico.map((evento) => ({
      ...evento,
      situacao: evento.situacao === 'ABERTO' ? 'PENDENTE' : evento.situacao,
    })),
    total: emCentavos(pedido.totalExato),
    itens: pedido.itens.map((item) => ({
      ...item,
      preco: emCentavos(item.precoUnitarioExato),
      subtotal: emCentavos(item.subtotalExato),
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

  function comTrava(executar) {
    const travas = globalThis.navigator?.locks;
    return travas ? travas.request(chaveCarrinho, executar) : executar();
  }

  function alterarCarrinho(alterar) {
    return comTrava(async () => {
      const dados = await carregarCarrinho();
      alterar(dados);
      gravarItens(dados.carrinho);
    });
  }

  function confirmarCompra(pedido, tentativa) {
    if (JSON.stringify(lerItens()) === tentativa.itens) gravarItens([]);
    armazenamento.removeItem(chaveTentativa);
    return pedidoDaApi(pedido);
  }

  async function recuperarCompra() {
    const tentativa = JSON.parse(armazenamento.getItem(chaveTentativa) ?? 'null');
    if (!tentativa) return;
    const pedido = await consultar('/pedidos/checkout/' + tentativa.id);
    if (pedido) return confirmarCompra(pedido, tentativa);
  }

  return {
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
    recuperarCompra: () => comTrava(recuperarCompra),
    finalizarCompra(entrada) {
      return comTrava(async () => {
        const anterior = await recuperarCompra();
        if (anterior) return anterior;
        const dados = await carregarCarrinho();
        const carrinho = resumirCarrinho(dados);
        if (!carrinho.apto || entrada.revisao !== carrinho.revisao) {
          throw new ErroDados('O carrinho mudou. Volte ao carrinho para revisar itens e preços.');
        }
        const cliente = await consultar('/clientes/' + Number(entrada.clienteId));
        if (!cliente) throw new ErroDados('Selecione um cliente cadastrado.');
        if (!Object.hasOwn(rotulosPagamento, entrada.pagamento)) {
          throw new ErroDados('Selecione uma forma de pagamento.');
        }
        const endereco = obterEndereco(cliente, entrada);
        const itens = JSON.stringify(dados.carrinho);
        const tentativaAnterior = JSON.parse(armazenamento.getItem(chaveTentativa) ?? 'null');
        const tentativa =
          tentativaAnterior?.itens === itens
            ? tentativaAnterior
            : { id: globalThis.crypto.randomUUID(), itens };
        armazenamento.setItem(chaveTentativa, JSON.stringify(tentativa));
        let pedido;
        try {
          pedido = await requisitar('/pedidos/checkout/' + tentativa.id, 'PUT', {
            clienteId: cliente.id,
            endereco,
            metodo: entrada.pagamento === 'CARTAO' ? 'CARTAO_CREDITO' : entrada.pagamento,
            resultado: entrada.resultado,
            itens: carrinho.itens.map(({ produtoId, quantidade, produto }) => ({
              produtoId,
              quantidade,
              precoEsperado: produto.precoExato,
            })),
          });
        } catch (erro) {
          if (erro.status >= 400 && erro.status < 500) armazenamento.removeItem(chaveTentativa);
          throw erro;
        }
        return confirmarCompra(pedido, tentativa);
      });
    },
    async atualizarSituacaoPedido(id, situacao) {
      return pedidoDaApi(await requisitar('/pedidos/' + id + '/situacao', 'PUT', { situacao }));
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
