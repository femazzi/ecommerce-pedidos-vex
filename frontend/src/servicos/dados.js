const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export class ErroDados extends Error {}

export const formatarMoeda = (centavos) => moeda.format(centavos / 100);

export function converterPreco(valor) {
  const texto = String(valor ?? '').trim();
  if (/^\d{1,9}(?:[.,]\d{1,2})?$/.test(texto)) {
    const [reais, centavos = ''] = texto.split(/[.,]/);
    const total = Number(reais) * 100 + Number(centavos.padEnd(2, '0'));
    if (total > 0) return total;
  }
  throw new ErroDados('Informe um preço maior que zero, com até duas casas decimais.');
}

function digitoCpf(digitos, tamanho) {
  let soma = 0;
  for (let i = 0; i < tamanho; i += 1) soma += Number(digitos[i]) * (tamanho + 1 - i);
  return ((soma * 10) % 11) % 10;
}

export function normalizarCep(valor) {
  const cep = String(valor ?? '').trim();
  if (!/^\d{5}-?\d{3}$/.test(cep)) throw new ErroDados('Informe um CEP de oito dígitos.');
  return cep.replace('-', '');
}

export const formatarCep = (cep) => cep.slice(0, 5) + '-' + cep.slice(5);

export function validarCliente(entrada, cpfAtual) {
  const nome = String(entrada.nome ?? '').trim();
  const email = String(entrada.email ?? '')
    .trim()
    .toLowerCase();
  const endereco = String(entrada.endereco ?? '').trim();
  const cpfInformado = String(cpfAtual ?? entrada.cpf ?? '').trim();
  const telefoneInformado = String(entrada.telefone ?? '').trim();
  const cpf = cpfInformado.replace(/\D/g, '');
  const telefone = telefoneInformado.replace(/\D/g, '');
  if (!nome || !endereco) throw new ErroDados('Informe o nome e o endereço com número.');
  if (
    !/^(?:\d{11}|\d{3}\.\d{3}\.\d{3}-\d{2})$/.test(cpfInformado) ||
    /^(\d)\1{10}$/.test(cpf) ||
    digitoCpf(cpf, 9) !== Number(cpf[9]) ||
    digitoCpf(cpf, 10) !== Number(cpf[10])
  ) {
    throw new ErroDados('Informe um CPF válido de 11 dígitos.');
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw new ErroDados('Informe um e-mail válido.');
  const cep = normalizarCep(entrada.cep);
  if (!/^[\d() .-]+$/.test(telefoneInformado) || !/^\d{10,11}$/.test(telefone)) {
    throw new ErroDados('Informe um telefone com DDD e 10 ou 11 dígitos.');
  }
  return { nome, cpf, email, telefone, endereco, cep };
}
