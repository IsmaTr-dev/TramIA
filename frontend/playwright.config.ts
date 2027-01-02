import { defineConfig, devices } from '@playwright/test';

// El sistema lo levanta y lo borra scripts/e2e.sh
export default defineConfig({
  testDir: 'e2e',
  // Comparten base de datos
  workers: 1,
  forbidOnly: !!process.env['CI'],
  reporter: 'list',
  use: {
    ...devices['Desktop Chrome'],
    // En local se usa el Chrome instalado; en CI, el que descarga Playwright
    channel: process.env['CI'] ? undefined : 'chrome',
    baseURL: 'http://localhost:4300',
    locale: 'es-ES',
    trace: 'retain-on-failure',
  },
});
