# ADR 0006: sin login, con una clave por módulo

Estado: aceptada (2027-01-02)

## Contexto

TramIA es un prototipo y no tiene usuarios ni pantalla de entrada. Aun así, la API no debe quedar abierta, la auditoría tiene que distinguir lo manual de lo hecho por el asistente, y MCP prohíbe reenviar a otra API el token con el que se llama a un servidor.

## Decisión

Cada llamante presenta su propia clave en `Authorization: Bearer`, una distinta para cada pareja de llamante y destino. El origen y el permiso de escritura salen de la clave. El navegador no guarda ninguna: la añade el proxy del frontend.

## Alternativas

- **Login con JWT:** identifica personas, que aquí no hay.
- **JWT por módulo, sin usuarios:** añade caducidad a cambio de emitir y renovar tokens; con los secretos en el mismo `.env` no protege mucho más.
- **API abierta en local:** cualquier proceso podría escribir y marcarse como quisiera.

## Consecuencias

- Quien pueda abrir el frontend puede hacer todo. No se expone en internet sin un control de acceso delante.
- En la auditoría el usuario es siempre `tramitador`.
- Las claves no caducan: para retirar una se cambia en `.env` y se reinicia.
- `expedientes-service` no prueba que alguien aprobara una acción: se fía de quien tiene la clave de `ia-service`.
- Cada salto usa su clave, así que no se reenvía ninguna.
- Añadir login más adelante obliga a sustituir `tramitador` por el usuario real.
