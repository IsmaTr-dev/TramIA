import { expect, test } from '@playwright/test';
import { campo, crearExpediente, elegir, nuevoNif } from './util';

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

  await page.goto(`/expedientes?nif=${nif}`);
  await elegir(page, 'Fase', 'Valoración');
  await page.getByRole('button', { name: 'Buscar' }).click();
  await expect(page.getByText('Ningún expediente cumple estos filtros')).toBeVisible();
  await elegir(page, 'Fase', 'Solicitud');
  await page.getByRole('button', { name: 'Buscar' }).click();
  await expect(fila).toBeVisible();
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

test('el buscador cabe a lo ancho, del móvil al escritorio', async ({ page }) => {
  for (const width of [375, 920, 1024, 1280]) {
    await page.setViewportSize({ width, height: 800 });
    await page.goto('/expedientes');
    await expect(page.getByRole('button', { name: 'Buscar' })).toBeVisible();

    const sobra = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );

    expect(sobra, `a ${width} px`).toBe(0);
  }
});

test('se puede buscar por un trozo del número, como el año', async ({ page }) => {
  const numero = await crearExpediente(page);
  const anio = numero.slice(0, numero.lastIndexOf('-'));

  await page.goto('/expedientes');
  await campo(page, 'Número').fill(anio.toLowerCase());
  await page.getByRole('button', { name: 'Buscar' }).click();

  await expect(page.getByRole('link', { name: numero })).toBeVisible();
});
