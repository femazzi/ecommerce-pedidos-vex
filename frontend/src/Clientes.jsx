import { Form, Link, useActionData, useLoaderData, useNavigation } from 'react-router-dom';
import { TabelaRegistros } from './Listagem.jsx';
import { AvisoFormulario, CabecalhoPagina } from './componentes.jsx';

const colunas = [
  { campo: 'nome', titulo: 'Nome' },
  { campo: 'email', titulo: 'E-mail' },
  {
    campo: 'telefone',
    titulo: 'Telefone',
    formatar: (valor) =>
      valor ? '(' + valor.slice(0, 2) + ') ' + valor.slice(2, -4) + '-' + valor.slice(-4) : '—',
  },
  {
    campo: 'acoes',
    titulo: 'Ações',
    formatar: (_, cliente) => (
      <Link
        className="link-painel"
        to={'/clientes/' + cliente.id + '/editar'}
        aria-label={'Editar ' + cliente.nome}
      >
        Editar
      </Link>
    ),
  },
];

export function Clientes() {
  const registros = useLoaderData();
  return (
    <section>
      <CabecalhoPagina titulo="Clientes" descricao="Cadastros disponíveis para os pedidos da loja.">
        <Link className="btn btn-vex" to="/clientes/novo">
          <i className="bi bi-plus-lg" aria-hidden="true" /> Novo cliente
        </Link>
      </CabecalhoPagina>
      <div className="painel">
        <TabelaRegistros
          titulo="Clientes cadastrados"
          mensagem="Nenhum cliente cadastrado."
          colunas={colunas}
          registros={registros}
        />
      </div>
    </section>
  );
}

export function FormCliente() {
  const cliente = useLoaderData();
  const retorno = useActionData();
  const enviando = useNavigation().state === 'submitting';
  return (
    <section>
      <CabecalhoPagina titulo={cliente ? 'Editar cliente' : 'Novo cliente'} />
      <Form method="post" className="painel caixa formulario">
        <AvisoFormulario erro={retorno?.erro} />
        <div className="grade-formulario">
          <label>
            Nome completo
            <input
              className="form-control"
              name="nome"
              autoComplete="name"
              required
              maxLength={120}
              defaultValue={cliente?.nome}
            />
          </label>
          <label>
            CPF
            <input
              className="form-control"
              name="cpf"
              inputMode="numeric"
              required
              maxLength={14}
              placeholder="000.000.000-00"
              defaultValue={cliente?.cpf}
              readOnly={Boolean(cliente)}
            />
          </label>
          <label>
            E-mail
            <input
              className="form-control"
              type="email"
              name="email"
              autoComplete="email"
              required
              maxLength={160}
              defaultValue={cliente?.email}
            />
          </label>
          <label>
            Telefone
            <input
              className="form-control"
              type="tel"
              name="telefone"
              autoComplete="tel-national"
              required
              maxLength={18}
              placeholder="(00) 00000-0000"
              defaultValue={cliente?.telefone}
            />
          </label>
          <label>
            CEP
            <input
              className="form-control"
              name="cep"
              autoComplete="postal-code"
              inputMode="numeric"
              required
              maxLength={9}
              placeholder="00000-000"
              defaultValue={cliente?.cep}
            />
          </label>
          <label>
            Endereço com número
            <input
              className="form-control"
              name="endereco"
              autoComplete="street-address"
              required
              maxLength={180}
              defaultValue={cliente?.endereco}
            />
          </label>
        </div>
        <div className="acoes">
          <button className="btn btn-vex" type="submit" disabled={enviando}>
            {enviando ? 'Salvando…' : 'Salvar cliente'}
          </button>
          <Link className="btn btn-outline-secondary" to="/clientes">
            Cancelar
          </Link>
        </div>
      </Form>
    </section>
  );
}
