import { expect, test } from '@playwright/test';

test('administra produtos e clientes persistidos no PostgreSQL', async ({ page, request }) => {
  await page.goto('/produtos/novo');
  await page.getByLabel('Nome', { exact: true }).fill('Hub de teste');
  await page.getByLabel('Código').fill('HUB-E2E');
  await page.getByLabel('Categoria').fill('Conectividade');
  await page.getByLabel('Preço (R$)').fill('119,90');
  await page.getByLabel('Estoque').fill('4');
  await page.getByRole('button', { name: 'Salvar produto' }).click();
  await expect(page.getByRole('row', { name: /Hub de teste/ })).toBeVisible();
  const produtos = await (await request.get('/api/produtos')).json();
  const produto = produtos.find(({ codigo }) => codigo === 'HUB-E2E');
  expect(produto).toMatchObject({ categoria: 'Conectividade', preco: 119.9, estoque: 4 });

  await page.getByRole('link', { name: 'Editar Hub de teste' }).click();
  await page.getByLabel('Nome', { exact: true }).fill('Hub revisado');
  await page.getByLabel('Estoque').fill('3');
  await page.getByRole('button', { name: 'Salvar produto' }).click();
  await expect(page.getByRole('row', { name: /Hub revisado/ })).toBeVisible();
  await page.goto('/catalogo');
  await expect(page.getByRole('heading', { name: 'Hub revisado' })).toBeVisible();
  await page.goto('/produtos');
  await page.getByRole('link', { name: 'Excluir Hub revisado' }).click();
  await page.getByRole('button', { name: 'Confirmar exclusão' }).click();
  await expect(page).toHaveURL('/produtos');
  expect((await request.get('/api/produtos/' + produto.id)).status()).toBe(404);

  const respostaFracionaria = await request.post('/api/produtos', {
    data: { codigo: 'FRAC-E2E', nome: 'Peça fracionária', categoria: 'Cabos', preco: 0.004, estoque: 1 },
  });
  expect(respostaFracionaria.status()).toBe(201);
  const fracionario = await respostaFracionaria.json();
  await page.goto('/produtos/' + fracionario.id + '/editar');
  await expect(page.getByLabel('Preço (R$)')).toHaveValue('0,004');
  await page.getByLabel('Nome', { exact: true }).fill('Peça revisada');
  await page.getByRole('button', { name: 'Salvar produto' }).click();
  await expect(page.getByRole('row', { name: /Peça revisada/ })).toBeVisible();
  expect(await (await request.get('/api/produtos/' + fracionario.id)).json()).toMatchObject({
    nome: 'Peça revisada',
    precoExato: '0.004',
  });

  await page.goto('/clientes/novo');
  await page.getByLabel('Nome completo').fill('Lia Teste');
  await page.getByLabel('CPF', { exact: true }).fill('123.456.789-09');
  await page.getByLabel('E-mail').fill('lia@example.com');
  await page.getByLabel('Telefone').fill('(16) 98888-6543');
  await page.getByLabel('CEP').fill('13560-001');
  await page.getByLabel('Endereço com número').fill('Rua das Flores, 30');
  await page.getByRole('button', { name: 'Salvar cliente' }).click();
  await page.getByRole('link', { name: 'Editar Lia Teste' }).click();
  await page.getByLabel('CEP').fill('13560-040');
  await page.getByRole('button', { name: 'Salvar cliente' }).click();
  await expect(page).toHaveURL('/clientes');
  const clientes = await (await request.get('/api/clientes')).json();
  expect(clientes.find(({ nome }) => nome === 'Lia Teste')).toMatchObject({
    cpf: '12345678909',
    cep: '13560040',
  });
});

test('recusa a compra, aprova uma vez e consulta a entrega após recarregar', async ({ page, request }) => {
  const produto = await (
    await request.post('/api/produtos', {
      data: {
        codigo: 'MOU-002',
        nome: 'Mouse sem fio',
        categoria: 'Mouses',
        preco: 10.005,
        estoque: 1,
      },
    })
  ).json();
  const cabo = await (
    await request.post('/api/produtos', {
      data: { codigo: 'CAB-E2E', nome: 'Cabo de teste', categoria: 'Cabos', preco: 10.005, estoque: 1 },
    })
  ).json();
  await request.post('/api/clientes', {
    data: {
      nome: 'Ana Checkout',
      cpf: '52998224725',
      email: 'ana@example.com',
      telefone: '16999999999',
      endereco: 'Rua do Teste, 12',
      cep: '13560001',
    },
  });
  await page.goto('/catalogo/' + produto.id);
  await page.getByRole('button', { name: 'Adicionar ao carrinho' }).click();
  await expect(page.getByRole('link', { name: 'Carrinho, 1 unidades' })).toBeVisible();
  await page.goto('/catalogo/' + cabo.id);
  await page.getByRole('button', { name: 'Adicionar ao carrinho' }).click();
  await page.getByRole('link', { name: 'Ver carrinho' }).click();
  await expect(page.getByLabel('Resumo do carrinho')).toContainText('20,01');
  await page.getByRole('link', { name: 'Ir para o checkout' }).click();
  await expect(page.getByLabel('Resumo do pedido')).toContainText('20,01');
  await page.getByRole('combobox', { name: 'Cliente', exact: true }).selectOption({ label: 'Ana Checkout' });
  await page.getByRole('combobox', { name: 'Forma de pagamento' }).selectOption('PIX');
  await page.getByRole('combobox', { name: 'Resultado da simulação' }).selectOption('RECUSADO');
  await page.getByRole('button', { name: 'Finalizar compra' }).click();
  await expect(page.getByRole('alert')).toContainText('não aprovado');
  const lerEstoque = async () => (await (await request.get('/api/produtos/' + produto.id)).json()).estoque;
  expect(await lerEstoque()).toBe(1);
  expect(await (await request.get('/api/pedidos')).json()).toEqual([]);

  await page.getByRole('combobox', { name: 'Resultado da simulação' }).selectOption('APROVADO');
  await page.getByRole('button', { name: 'Finalizar compra' }).click();
  await expect(page.getByText('Pedido registrado com sucesso.')).toBeVisible();
  await expect(page.getByText('Comprovante', { exact: true })).toBeVisible();
  await expect(page.getByText('20,01', { exact: false })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Carrinho, 0 unidades' })).toBeVisible();
  await page.getByRole('button', { name: 'Marcar como enviado' }).click();
  await expect(page.locator('[aria-current="step"]')).toContainText('Enviado');
  await page.getByRole('button', { name: 'Marcar como entregue' }).click();
  await expect(page.locator('[aria-current="step"]')).toContainText('Entregue');
  await page.reload();
  await expect(page.locator('[aria-current="step"]')).toContainText('Entregue');
  expect(await lerEstoque()).toBe(0);
});
