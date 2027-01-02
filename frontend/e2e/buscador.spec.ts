import { expect, test } from '@playwright/test';
import { campo, crearExpediente, nuevoNif } from './util';

test('se encuentra un alta por número, NIF y nombre en cualquier orden', async ({ page }) => {
  const nif = nuevoNif();
  const numero = await crearExpediente(page, { nif, nombre: 'Íñigo', apellidos: 'Muñoz Peña' });
  const fila = page.getByRole('row').filter({ hasText: numero });

  for (const [etiqueta, valor] of [
    ['Número', numero],
    ['NIF o NIE', nif.toLowerCase()],
    ['Nombre o apellidos', 'pena inigo'],
    ['Nombre o apellidos', 'Muñoz Íñigo'],
  ]) {
    await page.goto('/expedientes');
    await campo(page, etiqueta).fill(valor);
    await page.getByRole('button', { name: 'Buscar' }).click();
    await expect(fila).toBeVisible();
  }
});

test('los filtros se conservan al recargar, volver atrás y abrir un expediente', async ({
  page,
}) => {
  const nif = nuevoNif();
  const numero = await crearExpediente(page, { nif });
  await page.goto('/expedientes');
  await campo(page, 'NIF o NIE').fill(nif);
  await page.getByRole('button', { name: 'Buscar' }).click();
  await expect(page).toHaveURL(`/expedientes?nif=${nif}`);

  await page.reload();
  await expect(campo(page, 'NIF o NIE')).toHaveValue(nif);

  await page.getByRole('link', { name: numero }).click();
  await expect(page.getByText('TBA')).toBeVisible();
  await page.getByRole('link', { name: 'Volver a expedientes' }).click();
  await expect(page).toHaveURL(`/expedientes?nif=${nif}`);
  await expect(page.getByRole('link', { name: numero })).toBeFocused();

  await page.getByRole('link', { name: numero }).click();
  await page.goBack();
  await expect(campo(page, 'NIF o NIE')).toHaveValue(nif);
});
