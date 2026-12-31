# Bloque 2: dominio

STATUS: DRAFT · Depende de: 0 · Contexto común: [plan.md](../plan.md)

## Objetivo

Modelar procedimientos, expedientes y fases en `expedientes-service`, con las reglas de tramitación aplicadas en el servidor. Es la garantía de que ni una persona ni la IA pueden saltarse un requisito.

## Alcance

1. Migraciones Flyway con las tablas de definición, ejecución y auditoría descritas en el plan general.
2. Datos semilla del procedimiento de subvención: fases, transiciones, roles, documentos obligatorios y un JSON Schema por formulario.
3. Servicios de dominio: crear expediente, guardar formulario, registrar documento, calcular requisitos pendientes y avanzar de fase.
4. Auditoría de solo inserción en la misma transacción que el cambio.
5. Bloqueo optimista con la columna `version`.

## Reglas

- Un expediente conserva la versión del procedimiento con la que se creó.
- Una transición exige que exista, que el usuario tenga el rol, que el formulario valide contra su esquema y que estén los documentos obligatorios.
- "Requisitos pendientes" y "avanzar de fase" usan la misma lógica, para que nunca se contradigan.
- El dominio no sabe nada de la IA: solo recibe el origen de la acción y, si existe, el id de la aprobación.

## Fuera de este bloque

Controladores REST, login y almacenamiento de ficheros (bloque 3).

## Por decidir

- Campos del formulario y documentos obligatorios de cada fase.
- Cuándo se pasa por Subsanación y a qué fase se vuelve.
- Si se puede retroceder de fase, y si un desistimiento o una denegación son fases o estados finales.
- Si se puede editar una fase ya cerrada.
- Formato del número de expediente.
- Librería de validación de JSON Schema para Java.

## Criterios de aceptación

- Tests de integración con PostgreSQL real (Testcontainers) recorren el procedimiento completo, con y sin subsanación.
- No se avanza si falta un documento, el formulario no es válido, el rol no corresponde o la transición no existe. Cada caso indica qué falta.
- Dos ediciones simultáneas: una gana y la otra recibe un error de conflicto.
- Publicar una versión nueva del procedimiento no altera los expedientes existentes.
- Todo cambio deja un evento de auditoría; si la operación falla, no queda ninguno.
