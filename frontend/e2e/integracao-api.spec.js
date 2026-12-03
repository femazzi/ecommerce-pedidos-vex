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
