# TramIA

Tramitador de expedientes (procedimiento de ejemplo: subvención) con asistente de IA. Proyecto de portfolio, solo datos sintéticos. Alcance y decisiones: [docs/plan.md](docs/plan.md). Plan de cada bloque: `docs/bloques/`.

## Idioma

- Conversación, documentación y commits en español, con Conventional Commits (`feat:`, `fix:`).
- En el código, el dominio en español (`Expediente`, `Fase`) y los términos técnicos en inglés (`Repository`, `Controller`).

## Límites entre servicios

| Servicio | Hace | No hace |
|---|---|---|
| `expedientes-service` (Java) | Dominio, máquina de estados, documentos, auditoría, claves de acceso | No conoce la IA |
| `ia-service` (Python) | Extracción, agente, conversaciones, aprobaciones, consumo. Única pieza con la API key | No escribe en el esquema `expedientes`; usa la API |
| `mcp-server` (Python) | Tools y resources de solo lectura | Sin base de datos ni escrituras |
| `frontend` (Angular) | Interfaz | No llama a Claude |

## Comandos

Todo el sistema (requiere `.env`, ver `.env.example`):

```bash
docker compose up --build
```

`expedientes-service`, desde su carpeta (tests con Testcontainers: necesitan Docker):

```bash
./mvnw verify
./mvnw spotless:apply
```

Al cambiar la API, actualizar el contrato (desde `expedientes-service`) y regenerar los clientes (desde la raíz, requiere Java, Node y `uv`). El código generado no se edita:

```bash
./mvnw test -Dtest=ContratoTest -Dcontrato.actualizar=true
```

```bash
./scripts/generar-clientes.sh
```

`ia-service` y `mcp-server`, desde su carpeta:

```bash
uv run pytest
uv run ruff check .
uv run ruff format --check .
```

`frontend`, desde su carpeta, con Node 24 (`nvm use`):

```bash
npm test
npm run lint
npm start
```

Cargar los expedientes de ejemplo de `scripts/datos/expedientes.json`, desde la raíz y con Compose en marcha (repetirlo no duplica):

```bash
python3 scripts/poblar.py
```

Pruebas de extremo a extremo, desde la raíz. Levantan un sistema aparte en el puerto 4300 y lo borran al acabar; en local usan el Google Chrome instalado:

```bash
./scripts/e2e.sh
```

Comprobaciones con Compose en marcha, desde la raíz:

```bash
./scripts/verificar-permisos.sh
uv run --project mcp-server python scripts/verificar-mcp.py
```

## Convenciones

- Cada cambio empieza por su test.
- En `expedientes-service`, paquetes por funcionalidad y, en los grandes, subcarpetas por tipo (`service`, `dto`, `model`, `repository`, `internal`). `ArquitecturaTest` vigila que no haya ciclos ni accesos a lo interno de `expediente` desde fuera.
- Cada bloque se implementa en su propia rama, con su plan aprobado.
- `main` solo cambia con una pull request revisada, nunca con push directo. Se integra con "Create a merge commit".
- Secretos solo en variables de entorno. Sin contenido de documentos en los logs.
- No hay login ni usuarios. Cada módulo llama a los demás con su propia clave; el navegador no guarda ninguna.
