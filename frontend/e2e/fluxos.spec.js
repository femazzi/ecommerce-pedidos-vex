import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';

async function auditarAcessibilidade(page, rota) {
  const resultado = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'])
    .analyze();
  expect(
    resultado.violations.map(({ id, nodes }) => [id, nodes.flatMap((node) => node.target)]),
    rota,
  ).toEqual([]);
}

test('abre os filtros de operação pela visão geral', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('link', { name: /Pedidos pendentes/ }).click();
  await expect(page.getByLabel('Situação')).toHaveValue('PENDENTE');
  await page.goto('/');
  await page.getByRole('link', { name: /Produtos sem estoque/ }).click();
  await expect(page.getByRole('heading', { name: 'Produtos sem estoque' })).toBeVisible();
  await page.getByRole('link', { name: 'Limpar filtro' }).click();
  await expect(page.getByRole('heading', { name: 'Produtos sem estoque' })).toHaveCount(0);
});

test('filtra o catálogo e cadastra, edita e inativa um produto', async ({ page }) => {
  await page.goto('/catalogo');
  for (const [largura, colunas] of [
    [768, 2],
    [1440, 3],
  ]) {
    await page.setViewportSize({ width: largura, height: 900 });
    const grade = page.locator('.grade-produtos');
    await expect(grade).toBeVisible();
    expect(
      await grade.evaluate((elemento) => getComputedStyle(elemento).gridTemplateColumns.split(' ').length),
    ).toBe(colunas);
  }
  await page.getByLabel('Buscar produto').fill('teclado');
  await page.getByRole('button', { name: 'Filtrar' }).click();
  await expect(page.getByRole('heading', { name: 'Teclado mecânico' })).toBeVisible();
  await expect
    .poll(() => page.getByRole('img', { name: 'Teclado mecânico' }).evaluate((imagem) => imagem.naturalWidth))
    .toBeGreaterThan(0);
  await expect(page.getByRole('heading', { name: 'Mouse sem fio' })).toHaveCount(0);

  await page.getByRole('link', { name: 'Gerenciar produtos' }).click();
  await page.getByRole('link', { name: 'Novo produto' }).click();
  await page.getByLabel('Nome', { exact: true }).fill('Hub USB-C');
  await page.getByLabel('Código').fill('HUB-004');
  await page.getByLabel('Categoria').fill('Conectividade');
  await page.getByLabel('Preço (R$)').fill('119,90');
  await page.getByLabel('Estoque').fill('4');
  await page.getByRole('button', { name: 'Salvar produto' }).click();
  await expect(page.getByRole('row', { name: /Hub USB-C/ })).toBeVisible();

  await page.getByRole('link', { name: 'Editar Hub USB-C' }).click();
  await page.getByLabel('Nome', { exact: true }).fill('Hub de mesa');
  await page.getByRole('button', { name: 'Salvar produto' }).click();
  await page.getByRole('link', { name: 'Excluir Hub de mesa' }).click();
  await page.getByRole('link', { name: 'Cancelar' }).click();
  await expect(page.getByRole('row', { name: /Hub de mesa/ })).toBeVisible();
  await page.getByRole('link', { name: 'Excluir Hub de mesa' }).click();
  await page.getByRole('button', { name: 'Confirmar exclusão' }).click();
  await expect(page).toHaveURL('/produtos');
  await expect(page.getByRole('row', { name: /Hub de mesa/ })).toHaveCount(0);

  await page.goto('/catalogo');
  await expect(page.getByRole('heading', { name: 'Hub de mesa' })).toHaveCount(0);
});

test('exibe erro de CPF e salva as alterações do cliente', async ({ page }) => {
  await page.goto('/clientes/novo');
  await page.getByLabel('Nome completo').fill('Lia Souza');
  await page.getByLabel('CPF', { exact: true }).fill('111.111.111-11');
  await page.getByLabel('E-mail').fill('lia@example.com');
  await page.getByLabel('Telefone').fill('(16) 98888-6543');
  await page.getByLabel('CEP').fill('13560-001');
  await page.getByLabel('Endereço com número').fill('Rua das Flores, 30');
  await page.getByRole('button', { name: 'Salvar cliente' }).click();
  await expect(page.getByRole('alert')).toContainText('CPF válido');

  await page.getByLabel('CPF', { exact: true }).fill('123.456.789-09');
  await page.getByRole('button', { name: 'Salvar cliente' }).click();
  await page.getByRole('link', { name: 'Editar Lia Souza' }).click();
  await page.getByLabel('E-mail').fill('lia.souza@example.com');
  await page.getByRole('button', { name: 'Salvar cliente' }).click();
  await expect(page.getByRole('row', { name: /lia.souza@example.com/ })).toBeVisible();
});

test('conclui checkout mobile após recusa e acompanha a entrega', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto('/catalogo');
  await page.getByRole('link', { name: 'Mouse sem fio' }).click();
  await page.getByRole('button', { name: 'Adicionar ao carrinho' }).click();
  await expect(page.getByText('Adicionado ao carrinho.')).toBeVisible();
  await page.getByRole('link', { name: 'Ver carrinho' }).click();
  await page.reload();
  await page.getByRole('spinbutton', { name: 'Quantidade de Mouse sem fio' }).fill('2');
  await page.getByRole('button', { name: 'Atualizar', exact: true }).click();
  await expect(page.getByLabel('Resumo do carrinho')).toContainText('159,80');
  await auditarAcessibilidade(page, 'Carrinho preenchido');

  await page.getByRole('link', { name: 'Ir para o checkout' }).click();
  await expect(page.getByRole('heading', { name: 'Checkout' })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(360);
  await auditarAcessibilidade(page, 'Checkout');
  await page.getByRole('combobox', { name: 'Cliente', exact: true }).selectOption({ label: 'Ana Costa' });
  await page.getByRole('combobox', { name: 'Forma de pagamento' }).selectOption('PIX');
  await page.getByRole('combobox', { name: 'Resultado da simulação' }).selectOption('RECUSADO');
  await page.getByRole('button', { name: 'Finalizar compra' }).click();
  await expect(page.getByRole('alert')).toContainText('pagamento foi recusado');
  await page.getByRole('combobox', { name: 'Resultado da simulação' }).selectOption('APROVADO');
  await page.getByRole('button', { name: 'Finalizar compra' }).click();

  await expect(page.getByText('Pedido registrado com sucesso.')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Carrinho, 0 unidades' })).toBeVisible();
  await page.getByRole('button', { name: 'Marcar como enviado' }).click();
  await expect(page.locator('[aria-current="step"]')).toContainText('Enviado');
  await page.getByRole('button', { name: 'Marcar como entregue' }).click();
  await expect(page.locator('[aria-current="step"]')).toContainText('Entregue');
});

test('rotas principais passam na auditoria automatizada e cabem em 320 px', async ({ page }) => {
  test.setTimeout(60_000);
  await page.setViewportSize({ width: 320, height: 810 });
  for (const [rota, titulo] of [
    ['/', 'Visão geral da loja'],
    ['/catalogo', 'Catálogo'],
    ['/produtos/novo', 'Novo produto'],
    ['/catalogo/1', 'Teclado mecânico'],
    ['/produtos', 'Produtos'],
    ['/clientes', 'Clientes'],
    ['/carrinho', 'Carrinho'],
    ['/pedidos', 'Pedidos'],
    ['/clientes/novo', 'Novo cliente'],
    ['/pedidos/1', 'PED-2026-00001'],
    ['/rota-inexistente', 'Página não encontrada'],
  ]) {
    await page.goto(rota);
    await expect(page.getByRole('heading', { level: 1, name: titulo })).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth), rota).toBeLessThanOrEqual(320);
    await auditarAcessibilidade(page, rota);
  }
  await page.goto('/catalogo');
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Pular para o conteúdo' })).toBeFocused();
});
