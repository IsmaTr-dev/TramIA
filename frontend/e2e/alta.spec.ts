import { expect, test } from '@playwright/test';
import { campo, crear, nuevoNif, pdf, rellenarAlta, tabHasta } from './util';

test('el alta y el acceso al expediente se pueden hacer solo con teclado', async ({ page }) => {
  await page.goto('/expedientes');
  await tabHasta(page, page.getByRole('link', { name: 'Nuevo expediente' }));
  await page.keyboard.press('Enter');
  await expect(page.getByRole('heading', { level: 1 })).toBeFocused();

  const escribir = async (etiqueta: string, texto: string, cual = campo(page, etiqueta)) => {
    await tabHasta(page, cual);
    await page.keyboard.type(texto);
  };
  await escribir('NIF o NIE', nuevoNif());
  await escribir('Nombre', 'Lucía');
  await escribir('Apellidos', 'Peña');
  await escribir('Sexo', 'Mujer');
  await escribir('Correo electrónico', 'lucia@example.com');
  await escribir('Provincia', 'Sevilla');
  await escribir('Municipio', 'Sevilla');
  await escribir('Código postal', '41001');
  await escribir('Calle', 'Sierpes');
  await escribir('Número', '1');
  await escribir('Título del proyecto', 'Huerto del barrio');
  await escribir('Descripción', 'Proyecto de ejemplo');
  await escribir('Presupuesto total', '1.234,56');
  await escribir('Importe solicitado', '1000');
  // El orden de día, mes y año lo pone el idioma del navegador
  await tabHasta(page, campo(page, 'Fecha de inicio prevista'));
  await campo(page, 'Fecha de inicio prevista').fill('2027-03-01');

  await tabHasta(page, campo(page, 'Solicitud firmada'));
  const selector = page.waitForEvent('filechooser');
  await page.keyboard.press('Enter');
  await (await selector).setFiles(pdf);

  await tabHasta(page, page.getByRole('button', { name: 'Crear expediente' }));
  await page.keyboard.press('Enter');

  await expect(page.getByText(/Expediente SUB-\d{4}-\d{6} creado/)).toBeVisible();
  const enlace = page.getByRole('link', { name: /^SUB-/ });
  await tabHasta(page, enlace);
  await page.keyboard.press('Enter');
  await expect(page.getByRole('heading', { name: 'Escritorio de tramitación' })).toBeFocused();
});

test('si se pierde la respuesta, reintentar no duplica el expediente', async ({ page }) => {
  const nif = nuevoNif();
  await page.goto('/expedientes/nuevo');
  await rellenarAlta(page, { nif });

  // La petición llega al servicio, pero su respuesta no vuelve
  await page.route(
    '**/api/expedientes',
    async (route) => {
      expect((await route.fetch()).status()).toBe(201);
      await route.abort();
    },
    { times: 1 },
  );
  await crear(page);
  await expect(page.getByText('Reintentar no duplica el alta')).toBeVisible();
  await crear(page);

  await expect(page.getByText(/Expediente SUB-\d{4}-\d{6} creado/)).toBeVisible();
  await page.goto(`/expedientes?nif=${nif}`);
  await expect(page.getByText('1 expediente', { exact: true })).toBeVisible();
});

test('con datos sin guardar, volver atrás pregunta las veces que haga falta', async ({ page }) => {
  await page.goto('/expedientes');
  await page.getByRole('link', { name: 'Nuevo expediente' }).click();
  await campo(page, 'Nombre').fill('Ana');

  for (let vez = 0; vez < 2; vez++) {
    await page.goBack();
    await expect(page.getByText('Hay datos sin guardar.')).toBeVisible();
    await page.getByRole('button', { name: 'Seguir editando' }).click();
    await expect(page).toHaveURL('/expedientes/nuevo');
    await expect(campo(page, 'Nombre')).toHaveValue('Ana');
  }

  await page.goBack();
  await page.getByRole('button', { name: 'Descartar' }).click();
  await expect(page).toHaveURL('/expedientes');
});

test('tras el alta, volver atrás no lleva al formulario ya enviado', async ({ page }) => {
  await page.goto('/expedientes');
  await page.getByRole('link', { name: 'Nuevo expediente' }).click();
  await rellenarAlta(page);
  await crear(page);
  await expect(page.getByText(/Expediente SUB-\d{4}-\d{6} creado/)).toBeVisible();

  await page.goBack();

  await expect(page).toHaveURL('/expedientes');
});
