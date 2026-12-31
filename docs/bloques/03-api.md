# Bloque 3: API REST, login, documentos y OpenAPI

STATUS: DRAFT · Depende de: 2 · Contexto común: [plan.md](../plan.md)

## Objetivo

Exponer el dominio con una API que usen por igual Angular, `ia-service` y `mcp-server`. Es el contrato de todo lo que viene después.

## Alcance

1. Endpoints del plan general, con filtros y paginación en el buscador.
2. Login con usuarios de prueba y JWT con el rol `TRAMITADOR`, verificable desde los servicios Python.
3. Subida y descarga de documentos en un volumen, detrás de una interfaz que permita cambiar el almacenamiento.
4. Errores `ProblemDetail` con código estable y campos afectados.
5. `Idempotency-Key` en **todas** las escrituras, no solo en el alta: el bloque 9 la necesita para no ejecutar dos veces una aprobación.
6. OpenAPI versionado en el repo, generación de clientes para Angular y Python, y comprobación en CI.

## A tener en cuenta

- El alta lleva sus documentos (como mínimo, la solicitud firmada): datos y ficheros llegan en la misma operación.
- Faltan en la API del plan la consulta del catálogo de provincias y el endpoint para corregir el interesado.
- Validar el tipo real y el tamaño del fichero, no solo la extensión, y no usar nunca el nombre original como ruta.
- La auditoría distingue `MANUAL` de `ASISTENTE`. Un cliente cualquiera no debería poder falsear ese origen.
- La consulta de un documento debe servir tanto para descargarlo como para que la IA lo lea.
- Los mensajes de error los leerá también el agente: deben decir qué falta y cómo corregirlo.

## Fuera de este bloque

Interfaz, extracción de datos y registro de usuarios.

## Por decidir

- Firma del JWT: clave asimétrica (recomendada, los demás servicios solo verifican) o secreto compartido.
- Duración del token y si hay renovación.
- Cómo acredita `ia-service` que una acción viene del asistente.
- Tipos de fichero y tamaño máximo.
- Si un `TRAMITADOR` ve todos los expedientes o solo los suyos.
- Herramientas para generar los clientes de Angular y Python.

## Criterios de aceptación

- Una colección de peticiones o un test recorre un expediente del alta al cierre solo por API.
- Sin token se responde 401, y con un token sin el rol `TRAMITADOR`, 403.
- Repetir una escritura con la misma clave devuelve el mismo resultado sin duplicar nada; reutilizar la clave con otro contenido da error.
- Un fichero no permitido o demasiado grande se rechaza.
- La CI falla si el OpenAPI y los clientes generados no coinciden.
