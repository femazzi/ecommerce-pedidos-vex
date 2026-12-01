const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export class ErroDados extends Error {}

export const formatarMoeda = centavos => moeda.format(centavos / 100);

export function converterPreco(valor) {
  const texto = String(valor ?? '').trim();
  if (/^\d{1,9}(?:[.,]\d{1,2})?$/.test(texto)) {
    const [reais, centavos = ''] = texto.split(/[.,]/);
    const total = Number(reais) * 100 + Number(centavos.padEnd(2, '0'));
    if (total > 0) return total;
  }
  throw new ErroDados('Informe um preço maior que zero, com até duas casas decimais.');
}
