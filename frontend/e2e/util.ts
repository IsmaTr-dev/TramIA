import { expect, Locator, Page } from '@playwright/test';

/** Un NIF sintético con su letra, distinto en cada llamada. */
let numero = Date.now() % 90_000_000;
export function nuevoNif(): string {
  numero += 1;
  return String(numero).padStart(8, '0') + 'TRWAGMYFPDXBNJZSQVHLCKE'[numero % 23];
}

export const pdf = {
  name: 'solicitud de año.pdf',
  mimeType: 'application/pdf',
  buffer: Buffer.from('%PDF-1.7\nDocumento sintético\n%%EOF'),
};

/** La etiqueta exacta, lleve o no el asterisco de obligatorio. */
export const campo = (page: Page, etiqueta: string) =>
  page.getByLabel(new RegExp(`^\\s*${etiqueta}(\\s*\\*)?\\s*$`));

export const desplegable = (page: Page, etiqueta: string) =>
  page.getByRole('combobox', { name: etiqueta, exact: true });

export async function elegir(page: Page, etiqueta: string, opcion: string) {
  await desplegable(page, etiqueta).click();
  await page.getByRole('option', { name: opcion, exact: true }).click();
}

/**
 * Desde el buscador, como quien usa la aplicación. Hay que esperar al título: el buscador tiene
 * campos con las mismas etiquetas, y se rellenarían los suyos mientras carga el alta.
 */
export async function abrirAlta(page: Page) {
  await page.goto('/expedientes');
  await page.getByRole('link', { name: 'Nuevo expediente' }).click();
  await expect(page.getByRole('heading', { name: 'Nuevo expediente de subvención' })).toBeVisible();
}

/** Rellena el alta entera, sin enviarla. */
export async function rellenarAlta(
  page: Page,
  { nif = nuevoNif(), nombre = 'Ana', apellidos = 'García' } = {},
) {
  await campo(page, 'NIF o NIE').fill(nif);
  await campo(page, 'Nombre').fill(nombre);
  await campo(page, 'Apellidos').fill(apellidos);
  await elegir(page, 'Sexo', 'Mujer');
  await campo(page, 'Correo electrónico').fill('ana@example.com');
  await elegir(page, 'Provincia', 'Sevilla');
  await campo(page, 'Municipio').fill('Sevilla');
  await campo(page, 'Código postal').fill('41001');
  await campo(page, 'Calle').fill('Sierpes');
  await campo(page, 'Número').last().fill('1');
  await campo(page, 'Título del proyecto').fill('Huerto del barrio');
  await campo(page, 'Descripción').fill('Proyecto de ejemplo');
  await campo(page, 'Presupuesto total').fill('1.234,56');
  await campo(page, 'Importe solicitado').fill('1000,5');
  await campo(page, 'Fecha de inicio prevista').fill('01/03/2027');
  await campo(page, 'Solicitud firmada').setInputFiles(pdf);
}

export const crear = (page: Page) => page.getByRole('button', { name: 'Crear expediente' }).click();

/** Crea un expediente y devuelve su número. */
export async function crearExpediente(page: Page, interesado = {}): Promise<string> {
  await page.goto('/expedientes/nuevo');
  await rellenarAlta(page, interesado);
  await crear(page);
  const aviso = page.getByText(/Expediente SUB-\d{4}-\d{6} creado/);
  await expect(aviso).toBeVisible();
  return /SUB-\d{4}-\d{6}/.exec(await aviso.innerText())![0];
}

/** Avanza con el tabulador hasta el control: si no se llega, no es accesible con teclado. */
export async function tabHasta(page: Page, destino: Locator) {
  await expect(destino).toBeVisible();
  for (let i = 0; i < 60; i++) {
    if (await destino.evaluate((el) => el === document.activeElement)) return;
    await page.keyboard.press('Tab');
  }
  await expect(destino).toBeFocused();
}
