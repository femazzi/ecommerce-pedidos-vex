import { ErroDados } from './dados.js';
import { arredondarCentavos, lerDecimal, somarDecimais } from './moeda.js';

export function resumirCarrinho(dados) {
  let totalExato = { unidades: 0n, divisor: 1n };
  const itens = dados.carrinho.map(({ produtoId, quantidade }) => {
    const produto = dados.produtos.find((item) => item.id === produtoId);
    const disponivel = Boolean(produto?.ativo && produto.estoque >= quantidade);
    const valor =
      produto?.precoExato == null
        ? { unidades: BigInt(produto?.preco ?? 0), divisor: 100n }
        : lerDecimal(produto.precoExato);
    const subtotalExato = { ...valor, unidades: valor.unidades * BigInt(quantidade) };
    totalExato = somarDecimais(totalExato, subtotalExato);
    return { produtoId, quantidade, produto, disponivel, subtotal: arredondarCentavos(subtotalExato) };
  });
  const total = arredondarCentavos(totalExato);
  return {
    itens,
    quantidade: itens.reduce((soma, item) => soma + item.quantidade, 0),
    total,
    revisao: JSON.stringify(
      itens.map((item) => [item.produtoId, item.quantidade, item.produto?.precoExato ?? item.produto?.preco]),
    ),
    apto: itens.length > 0 && itens.every((item) => item.disponivel) && Number.isSafeInteger(total),
  };
}

export function definirQuantidade(dados, produtoId, valor, acumular = false) {
  const id = Number(produtoId);
  const texto = String(valor ?? '').trim();
  if (!/^\d{1,3}$/.test(texto) || Number(texto) < 1) {
    throw new ErroDados('Informe uma quantidade inteira de 1 a 999.');
  }
  const produto = dados.produtos.find((item) => item.id === id && item.ativo);
  if (!produto) throw new ErroDados('Este produto não está mais disponível.');
  const item = dados.carrinho.find((item) => item.produtoId === id);
  if (!acumular && !item) throw new ErroDados('Esse item já saiu do carrinho.');
  const quantidade = Number(texto) + (acumular ? (item?.quantidade ?? 0) : 0);
  if (quantidade > 999 || quantidade > produto.estoque) {
    throw new ErroDados('Quantidade acima do estoque disponível para ' + produto.nome + '.');
  }
  if (item) item.quantidade = quantidade;
  else dados.carrinho.push({ produtoId: id, quantidade });
}
