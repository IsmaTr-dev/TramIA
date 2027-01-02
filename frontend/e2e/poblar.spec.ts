import { execFileSync } from 'node:child_process';
import { expect, test } from '@playwright/test';

test('cargar los expedientes de ejemplo dos veces no los duplica', async ({ page, baseURL }) => {
  const poblar = () =>
    execFileSync('python3', ['../scripts/poblar.py', `${baseURL}/api`], { encoding: 'utf8' });
  const total = async (filtro = '') =>
    (await (await page.request.get(`/api/expedientes?${filtro}`)).json()).total as number;

  expect(poblar()).toContain('12 expedientes');
  const cargados = await total();
  poblar();

  expect(await total()).toBe(cargados);
  for (const fase of ['SOLICITUD', 'VALORACION', 'RESOLUCION', 'CIERRE']) {
    expect(await total(`fase=${fase}`), fase).toBeGreaterThan(0);
  }
  // Con tildes y eñes, para probar la búsqueda
  await page.goto('/expedientes?nombre=pena+inigo');
  await expect(page.getByRole('cell', { name: 'Muñoz Peña, Íñigo' }).first()).toBeVisible();
});
