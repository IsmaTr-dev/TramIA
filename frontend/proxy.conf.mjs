// Proxy de `npm start`. Como nginx en Compose, pone la clave: el navegador no la conoce.
import { existsSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

// El mismo .env de la raíz que usa Compose
const env = fileURLToPath(new URL('../.env', import.meta.url));
if (existsSync(env)) {
  process.loadEnvFile(env);
}

const clave = process.env['CLAVE_EXPEDIENTES_FRONTEND'];
if (!clave) {
  throw new Error('Falta CLAVE_EXPEDIENTES_FRONTEND en el .env de la raíz (ver .env.example)');
}

export default {
  '/api': {
    target: 'http://localhost:8080',
    pathRewrite: { '^/api': '' },
    headers: { authorization: `Bearer ${clave}` },
  },
  '/ia': { target: 'http://localhost:8000', pathRewrite: { '^/ia': '' } },
};
