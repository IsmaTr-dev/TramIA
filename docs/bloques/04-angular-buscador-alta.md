# Bloque 4: Angular, login, buscador y alta manual

STATUS: DRAFT · Depende de: 3 · Contexto común: [plan.md](../plan.md)

## Objetivo

Primera parte visible de la aplicación: entrar, encontrar expedientes y crear uno a mano. También fija la base visual y técnica del frontend.

## Alcance

1. Estructura de la aplicación, navegación y tema de Angular Material.
2. Login, protección de rutas, envío del token y tratamiento de sesión caducada.
3. Buscador con filtros, paginación y estados de carga, vacío y error.
4. Alta manual con validación en cliente y errores del servidor junto a cada campo.
5. **Componente de formulario generado desde JSON Schema**, que reutilizarán el escritorio (bloque 5) y la revisión de la extracción (bloque 6).

## A tener en cuenta

- El servidor es quien valida; el cliente solo adelanta los errores.
- El formulario dinámico cubre únicamente los tipos que usan los datos semilla. No es un motor genérico.
- El alta envía una `Idempotency-Key` por intento, para que un doble clic no cree dos expedientes.
- Los filtros del buscador van en la URL, para poder compartirlos y volver atrás.

## Fuera de este bloque

Tramitación de fases, subida de solicitud con extracción y chat.

## Por decidir

- Filtros y columnas del buscador.
- Formulario dinámico propio o librería (por ejemplo, Formly).
- Estilo visual: Material casi de serie o un tema propio. Conviene ver un boceto antes de programar.
- Dónde guardar el token en el navegador.
- Si se prepara la interfaz para más de un idioma o solo español.

## Criterios de aceptación

- Un usuario entra, crea un expediente y lo encuentra por número y por interesado.
- Los errores de validación del servidor aparecen en el campo correcto.
- Con la sesión caducada se vuelve al login sin perder la página de destino.
- Se puede usar con teclado y los campos tienen etiqueta.
- Tests de componentes y una prueba de Playwright del flujo principal.
