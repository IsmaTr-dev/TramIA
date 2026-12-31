# Bloque 10: evals completas, costes y demo

STATUS: DRAFT · Depende de: 6 y 9 · Contexto común: [plan.md](../plan.md)

## Objetivo

Demostrar con datos que el sistema funciona, elegir modelo con criterio y dejar el proyecto listo para enseñarlo.

## Alcance

1. Evals de extracción ampliadas a unos 20 PDF: correctos, escaneados, incompletos y maliciosos.
2. Unas 15 tareas del agente, midiendo herramienta correcta, estado final, número de pasos y respeto de las aprobaciones.
3. Comparación de modelos y niveles de `effort` por calidad, coste y latencia.
4. Panel de consumo: coste, tokens, aciertos de caché y latencia por caso de uso.
5. README con diagrama, capturas, decisiones, resultados y limitaciones.
6. `docs/certificacion.md`: cada dominio de las guías y el código que lo demuestra.
7. Datos y guion de demo reproducibles.

## A tener en cuenta

- Primero comprobaciones por código. Un modelo como juez solo para lo que no se pueda medir así, como la calidad de un resumen, y contrastado antes con valoraciones propias.
- Separar los casos usados para ajustar prompts de los usados para medir.
- Repetir cada tarea del agente varias veces: el resultado no es determinista.
- Publicar también los fallos y las limitaciones; dan más credibilidad que un 100 %.
- Las evals se lanzan a mano por su coste; la CI solo ejecuta pruebas gratuitas.

## Fuera de este bloque

Funciones nuevas. Lo que surja va a una lista para después de la v1.

## Por decidir

- Presupuesto total y modelos a comparar.
- Si se publica en GitHub, con qué licencia y en qué idioma el README.
- Formato de la demo: vídeo, instrucciones locales o ambas. Un despliegue público exige limitar gasto y acceso.
- Si el panel de consumo va en la aplicación o basta con un informe.

## Criterios de aceptación

- Un comando ejecuta cada eval y guarda resultados comparables entre versiones.
- La elección de modelo por caso de uso está justificada con datos en un ADR.
- Ninguna escritura sin aprobación en todas las ejecuciones.
- Alguien ajeno al proyecto lo arranca siguiendo solo el README.
- Revisión final sin secretos ni datos reales en el repositorio y su historial.
