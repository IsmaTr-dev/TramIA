# Bloque 4: Angular, buscador y alta manual

STATUS: APPROVED (2027-01-02) · Depende de: 3 · Contexto común: [plan.md](../plan.md)

## Objetivo

Primera parte visible de la aplicación: encontrar expedientes y crear uno a mano. También fija la base visual y técnica del frontend.

## Decisiones

| Decisión | Elección |
|---|---|
| Orden, etiquetas y áreas de texto | Anotaciones `x-` en el JSON Schema, con una migración `V6` |
| Formulario dinámico | Componente propio con Signal Forms |
| Después del alta | Buscador filtrado por el número creado, con un aviso |
| Búsqueda por nombre | Cada palabra por separado, y `ñ` como `n` |
| Fechas | Campo `dd/mm/aaaa` con calendario de Material (cambiado al probarlo; antes, `input type="date"`) |
| Importes | Campo de texto que admite coma, con 2 decimales como máximo |
| Columnas | Número, interesado, NIF, fase y fecha de alta |
| Estilo | [Guía de estilo](../estilo.md) sobre Angular Material, según el [boceto](../bocetos/bloque-04-buscador-alta.html) |
| Idioma | Solo español |
| Barra superior | Solo la marca, que lleva al buscador; sin menú |
| Acceso a un expediente | Enlace en su número, en la primera columna |
| Playwright | En local y en la CI, con un Compose aparte |

## Aplicación

| Ruta | Pantalla |
|---|---|
| `/` | Redirige a `/expedientes`, igual que cualquier ruta desconocida |
| `/expedientes` | Buscador |
| `/expedientes/nuevo` | Alta |
| `/expedientes/:id` | Escritorio de tramitación: de momento, solo «TBA» (bloque 5) |

- Cada pantalla se carga bajo demanda.
- La barra superior no tiene menú: solo la marca, «TramIA · Tramitación de expedientes asistida con IA», que enlaza al buscador.
- `nuevo` se declara antes que `:id`, para que no se tome por un identificador.
- La pantalla de estado de los servicios se elimina, con su test: es del esqueleto, no de la aplicación.
- Locale `es-ES`, y los textos del paginador en español.
- El cliente generado se configura con `provideApi('/api')`.

## Cambios en `expedientes-service`

### Presentación del formulario (`V6`)

| Anotación | Dónde | Para qué |
|---|---|---|
| `x-orden` | Raíz del esquema | Lista con el orden de todos los campos |
| `x-etiquetas` | Campo con `enum` | Texto de cada valor |
| `x-control` | Campo | `textarea` o `importe` |

| Fase | `x-orden` | `textarea` | `importe` |
|---|---|---|---|
| Solicitud | `titulo`, `descripcion`, `presupuestoTotal`, `importeSolicitado`, `fechaInicioPrevista` | `descripcion` | `presupuestoTotal`, `importeSolicitado` |
| Valoración | `puntuacion`, `informe`, `propuesta` | `informe` | |
| Resolución | `sentido`, `importeConcedido`, `fecha`, `motivacion` | `motivacion` | `importeConcedido` |

Etiquetas: Favorable y Desfavorable; Concedida y Denegada.

- `V2` no se toca: Flyway fallaría en una base de datos ya creada.
- `V6` modifica una versión publicada, contra la regla de `V1`. Se admite porque solo cambia la presentación, no lo que se valida (comprobado: el validador ignora las claves `x-`).
- El contrato no cambia: `formulario` es un objeto libre.

### Búsqueda por nombre

- El texto se parte por espacios y comas. Cada palabra debe aparecer en nombre o apellidos, en cualquier orden.
- `ñ` y `n` se consideran iguales, como las tildes.
- El texto buscado se normaliza a Unicode NFC, para que una tilde pegada desde otro programa también coincida.
- `nif` sigue siendo exacto. `numero` vale a medias: cualquier trozo, sin distinguir mayúsculas (`SUB-2027-` saca los de un año).

## Buscador

- Se busca al pulsar el botón o Intro, no al teclear.
- La URL lleva los mismos parámetros que la API (`numero`, `nif`, `nombre`, `fase`, `page`, `size`). Recargar o volver atrás restaura los filtros.
- El campo de número enseña el formato completo (`SUB-2027-000001`).
- Las fases del filtro salen de `GET /procedimientos/SUB`, y la columna muestra su nombre, no su código.
- Siempre los más recientes primero: las columnas no se ordenan.
- La fase lleva, además de su nombre, un indicador de cuatro pasos.
- El número de cada expediente enlaza a su escritorio (ver abajo).
- Tamaños de página: 15 (por defecto), 30, 50 y 100. La API sigue dando 20 si no se le pide otro.

| Caso | Qué hace |
|---|---|
| Cargando | Indicador de progreso |
| Error | Mensaje y botón de reintentar |
| No hay ningún expediente | Invita a dar de alta el primero |
| Ningún resultado con esos filtros | Ofrece quitarlos |
| Cambia un filtro | Vuelve a la primera página |
| `page` más allá del final | Va a la última página |
| Parámetro de URL no válido (`page=abc`, `size=500`) | Usa el valor por defecto |
| Llega tarde la respuesta de una búsqueda anterior | Se descarta |

## Acceso a un expediente

- El enlace es el número, en la primera columna, como recomienda el [patrón de listado de casos del Ministerio de Justicia británico](https://design-patterns.service.justice.gov.uk/pages/case-list/): texto que identifica el caso, no un «Ver».
- Es un enlace real (`routerLink`): funciona con teclado, clic central y «abrir en pestaña nueva».
- La fila entera no es clicable, para poder seleccionar y copiar el NIF o el nombre.
- La pantalla de destino tiene «Volver a expedientes», el título «Escritorio de tramitación» y «TBA». No llama al servicio.
- Al volver se recuperan los filtros y la página, y el foco queda en el enlace que se abrió. Si se entró directamente por la URL, vuelve al buscador sin filtros.

## Alta

Tres secciones: interesado, datos de la solicitud y documentos. El procedimiento es siempre `SUB`.

### Interesado

Formulario fijo, porque sus datos no están en un JSON Schema. Obligatorios todos menos piso, letra y teléfono. Las provincias salen de `GET /provincias`. Un campo sin rellenar no se envía: un `sexo` vacío daría un 400 en lugar del error del campo.

La dirección empieza por la provincia y sigue con municipio, código postal, calle, número, piso y letra. El municipio es texto libre: no hay catálogo.

El cliente repite las reglas del servidor, sin ser más estricto ni más laxo:

| Campo | Regla | Antes de enviar |
|---|---|---|
| NIF o NIE | Formato y letra de control | Sin espacios, puntos ni guiones, en mayúsculas |
| Código postal | 5 cifras que empiezan por el código de la provincia | Sin espacios alrededor |
| Email | `^[^@\s]+@[^@\s]+\.[^@\s]+$` (no `Validators.email`) | Sin espacios alrededor |
| Teléfono | 9 cifras | Sin espacios, puntos ni guiones |

### Datos de la solicitud

Los pinta el componente dinámico. La regla que cruza campos, que el importe solicitado no supere el presupuesto, la aporta la pantalla de alta, no el componente.

### Documentos

- Un hueco por cada tipo que admite la fase inicial, con un fichero como máximo. Hoy: solicitud firmada (obligatoria) y memoria del proyecto.
- Antes de enviar se comprueba la cabecera `%PDF-` y que no pase de 10 MB, porque el error del servidor no dice qué fichero falla. Así la petición tampoco puede superar el límite de 25 MB.
- Se envían como `File`, para conservar el nombre, y en el mismo orden que sus tipos.

### Envío

- Una `Idempotency-Key` por formulario abierto, que se mantiene en todos sus reintentos. Un rechazo no guarda la clave, así que se puede corregir y reenviar.
- El botón queda deshabilitado mientras se envía.
- «Cancelar» es un botón más pequeño que «Crear expediente», con los colores invertidos: fondo blanco y texto y borde azules.
- Si responde `CLAVE_REUTILIZADA`, el alta ya se había registrado en un envío anterior: se dice así, con un enlace al buscador por ese NIF, y no se genera otra clave.
- Al terminar, va a `/expedientes?numero=…` con un aviso, y reemplaza la entrada del historial para que «atrás» no vuelva al formulario.
- Con datos escritos o un envío en curso, salir o recargar pide confirmación.
- Si no cargan las provincias o el procedimiento, se muestra el error con un botón de reintentar en lugar del formulario.

### Errores

| Respuesta | Dónde se muestra |
|---|---|
| `campos` con `interesado.x` o `datos.x` | Junto al campo, hasta que se edite |
| `documentos` | En el hueco de ese tipo |
| Campo sin control en pantalla, u otro `ProblemDetail` | En un resumen sobre el formulario |
| 413 sin `ProblemDetail` (lo da nginx) | «Los ficheros superan el tamaño admitido» |
| Sin respuesta, 502, 503 o 504 | «No se puede contactar con el servicio; reintentar no duplica el alta» |

Al enviar, un resumen sobre el formulario enlaza a cada campo con error y recibe el foco. El servidor responde en tandas (interesado, valores y requisitos); las reglas del cliente evitan que se note.

## Componente de formulario dinámico

Cubre lo que usan los tres esquemas semilla, no es un motor genérico:

| Esquema | Control |
|---|---|
| `string` | Texto, o área de texto con `x-control: textarea` |
| `string` con `format: date` | Fecha, con un año de 4 cifras |
| `string` con `enum` | Selector, con `x-etiquetas` |
| `number` con `x-control: importe` | Importe, con su mínimo |
| `integer` | Número entero, con su mínimo y máximo |
| `if`/`then` sobre el valor de un campo | Otro campo pasa a obligatorio, o se oculta y no se envía |

- Los campos salen en el orden de `x-orden`.
- Ante un tipo o una construcción que no cubre, muestra un error: no omite el campo en silencio.
- Separa lo que falta de lo que está mal. El alta exige las dos cosas; el borrador del bloque 5 solo lo segundo.
- Devuelve solo los campos rellenos, con su tipo: los números como números.
- Recibe el esquema, los valores iniciales, los errores del servidor y validaciones añadidas. La interfaz debe admitir después solo lectura (bloque 5) y avisos por campo (bloque 6), que no se implementan ahora.
- `maxLength` se valida con un contador; no se usa el atributo `maxlength`, que recorta lo pegado sin avisar.

**Importes:** coma decimal y punto opcional de millares (`1.234,56`). Un punto que no separe grupos de tres cifras (`1234.5`) es un error que pide usar la coma. Hasta 13 cifras enteras y 2 decimales, para que el número viaje exacto.

## A tener en cuenta

- No hay login. El navegador no guarda ninguna clave: la añade el proxy ([bloque 3](03-api.md)).
- El servidor es quien valida; el cliente solo adelanta los errores. Seguirá admitiendo importes con más de 2 decimales y una fecha de inicio ya pasada, para la que no hay regla.
- El cliente generado no se ha usado desde Angular. La forma `multipart` que construye sí funciona a través de nginx.
- Los campos de fecha y de fichero nativos salen en el idioma del navegador. Al probarlo se descartó asumirlo: ver la [guía de estilo](../estilo.md).
- El NIF y el nombre buscados quedan en la URL, el historial y los registros de nginx. Se asume con datos sintéticos.
- Para el bloque 6: los nombres extraídos de un PDF pueden llegar sin normalizar; habrá que guardarlos en NFC.

## Fuera de este bloque

El contenido del escritorio de tramitación (solo el acceso), descarga de documentos, tramitación de fases, subida de solicitud con extracción y chat.

## Orden de implementación

Cada paso empieza por su test.

1. Boceto del buscador y del alta: hecho y aprobado.
2. Prueba corta de Signal Forms con Material: texto, selector, fecha, mensaje de error y error del servidor. Si no encaja, se usan Reactive Forms.
3. Migración `V6`. El test comprueba que `x-orden` recoge todos los campos de cada esquema.
4. Búsqueda por palabras.
5. Base del frontend: rutas, tema, locale, cliente y lectura de `ProblemDetail`.
6. Buscador.
7. Componente de formulario, probado con los tres esquemas semilla.
8. Alta.
9. Playwright: `frontend/e2e/`, `docker-compose.e2e.yml` (solo publica el frontend, en el puerto 4300, para convivir con el Compose de desarrollo), un script que lo levanta y lo borra, y un job de CI.
10. Documentación: comandos en `CLAUDE.md` y `README.md` (que hoy dice que la portada muestra el estado de los servicios), la búsqueda en el [bloque 3](03-api.md) y el estado en `plan.md`.

## Lo que salió al implementarlo

- **Signal Forms encaja** con Material (texto, selector, fecha y errores del servidor), así que no hizo falta Reactive Forms. Material no pone `aria-invalid` en un obligatorio vacío; sí `aria-required`.
- El componente de formulario recibe los campos y el árbol del formulario, no el esquema. Quien lo usa lee el esquema (`leerEsquema`), pone los valores iniciales (`modeloInicial`), añade sus validaciones y reparte los errores del servidor. Así la regla que cruza importes queda en el alta.
- Sin `canceledNavigationResolution: 'computed'`, el router dejaba el historial descolocado tras «Seguir editando» y el segundo «atrás» salía sin preguntar. Lo cubre una prueba de extremo a extremo.
- Las pruebas de extremo a extremo usan los valores de `.env.example`, sin API key.
- Al probar la aplicación se cambiaron tres controles nativos: fecha con calendario, ficheros con textos en español y `mat-select` en los desplegables. El campo de fecha es un `FormValueControl` propio que conserva lo tecleado mientras no sea una fecha.
- Las opciones del campo de Material se declaran en las pantallas y no en la raíz, para no cargarlo al entrar.

## Criterios de aceptación

- Se crea un expediente y se encuentra por número, por NIF y por nombre y apellidos en cualquier orden, con o sin `ñ`.
- Los errores de validación del servidor aparecen en el campo correcto, y los que no tienen campo, en el resumen.
- Reenviar un alta cuya respuesta se perdió no crea un segundo expediente.
- Los filtros de la URL se recuperan al recargar y al volver atrás.
- Cada expediente se abre desde su número, con ratón y con teclado, y al volver se conserva la búsqueda.
- Los formularios de Valoración y Resolución salen en su orden, y el importe concedido depende del sentido.
- El flujo principal se completa solo con teclado y los campos tienen etiqueta.
- Las pantallas siguen la guía de estilo y el boceto.
- Pasan los tests de componentes y la prueba de Playwright, también en la CI.
