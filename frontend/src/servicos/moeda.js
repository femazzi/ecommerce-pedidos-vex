export function lerDecimal(valor) {
  const [inteiro, fracao = ''] = valor.split('.');
  return {
    unidades: BigInt(inteiro + fracao),
    divisor: 10n ** BigInt(fracao.length),
  };
}

export function somarDecimais(a, b) {
  const divisor = a.divisor > b.divisor ? a.divisor : b.divisor;
  return { unidades: a.unidades * (divisor / a.divisor) + b.unidades * (divisor / b.divisor), divisor };
}

export function arredondarCentavos({ unidades, divisor }) {
  return Number((unidades * 100n + divisor / 2n) / divisor);
}
