# Bloque 4: Angular, buscador y alta manual

STATUS: DRAFT · Depende de: 3 · Contexto común: [plan.md](../plan.md)

## Objetivo

Primera parte visible de la aplicación: encontrar expedientes y crear uno a mano. También fija la base visual y técnica del frontend.

## Alcance

1. Estructura de la aplicación, navegación y tema de Angular Material.
2. Buscador con filtros, paginación y estados de carga, vacío y error.
3. Alta manual con validación en cliente y errores del servidor junto a cada campo.
4. **Componente de formulario generado desde JSON Schema**, que reutilizarán el escritorio (bloque 5) y la revisión de la extracción (bloque 6).

## A tener en cuenta

- No hay login. El navegador no guarda ninguna clave: la añade el proxy ([bloque 3](03-api.md)).
- El servidor es quien valida; el cliente solo adelanta los errores.
- El cliente de la API ya está generado en `src/app/api/`; se configura con `provideApi('/api')`. Subir ficheros con él no está probado contra el servicio.
- El formulario llega como JSON Schema guardado en `jsonb`, que no conserva el orden de los campos: hay que fijarlo (la lista `required` sí lo conserva, pero no incluye `importeConcedido`).
- Los errores señalan el campo con su sección: `interesado.nif`, `datos.titulo`.
- El formulario dinámico cubre únicamente los tipos que usan los datos semilla. No es un motor genérico.
- El alta envía una `Idempotency-Key` por intento, para que un doble clic no cree dos expedientes.
- Los filtros del buscador van en la URL, para poder compartirlos y volver atrás.

## Fuera de este bloque

Tramitación de fases, subida de solicitud con extracción y chat.

## Por decidir

- Columnas del buscador. Los filtros los fija la API (bloque 3).
- Formulario dinámico propio o librería (por ejemplo, Formly).
- Estilo visual: Material casi de serie o un tema propio. Conviene ver un boceto antes de programar.
- Si se prepara la interfaz para más de un idioma o solo español.

## Criterios de aceptación

- Se crea un expediente y se encuentra por número y por interesado.
- Los errores de validación del servidor aparecen en el campo correcto.
- Se puede usar con teclado y los campos tienen etiqueta.
- Tests de componentes y una prueba de Playwright del flujo principal.
