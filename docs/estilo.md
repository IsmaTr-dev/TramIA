# Guía de estilo

Vale para todas las pantallas de TramIA. Referencia visual aprobada (2027-01-02): [boceto del buscador y el alta](bocetos/bloque-04-buscador-alta.html). El boceto es HTML suelto con datos de ejemplo; la aplicación lo reproduce con Angular Material.

## Tono

Herramienta de trabajo de una administración: sobria, clara y densa en lo justo. Sin degradados ni sombras, sin adornos y sin etiquetas de colores. El color señala algo: dónde se puede actuar, qué está mal o qué requiere atención.

## Color

Contraste sobre blanco, salvo que se indique. El texto necesita 4,5; los bordes de los controles, 3.

| Nombre | Valor | Contraste | Uso |
|---|---|---|---|
| `space-indigo` | `#21295c` | 13,7 | Barra superior y texto principal |
| `regal-navy` | `#1b3b6f` | 11,0 | Botón principal al pasar el ratón |
| `baltic-blue` | `#065a82` | 7,5 | Botones |
| `cerulean` | `#1c7293` | 5,4 | Enlaces y foco |
| `powder-blue` | `#9eb3c2` | 2,2 (6,3 sobre `space-indigo`) | Separadores y texto sobre la barra. Nunca texto ni borde de campo sobre blanco |
| `bright-amber` | `#f0c808` | 1,6 (8,4 con `space-indigo`) | «Requiere tu atención»: borde de avisos y foco sobre la barra. Nunca texto sobre blanco |
| `papaya-whip` | `#fff1d0` | 12,2 con `space-indigo` | Fondo de avisos y de la fila recién creada |

Colores que completan la paleta:

| Uso | Valor |
|---|---|
| Error | `#b3261e` |
| Éxito | `#1e6b45` |
| Borde de campos | `#5f7d93` |
| Texto secundario | `#47566e` |
| Fondo de página | `#f2f5f7` |
| Fondo de hojas y campos | `#ffffff` |
| Líneas y bordes de hojas | `#d6e0e7` |
| Fila al pasar el ratón | `#eef4f7` |

Solo modo claro.

## Tipografía

- Instrument Sans (licencia en [OFL.txt](bocetos/OFL.txt)), servida por la aplicación, no desde Google Fonts.
- Texto a 15 px; etiquetas y cabeceras de tabla a 13 px y en negrita media; título de pantalla a 28 px.
- Cifras tabulares en tablas e importes.
- Mayúscula solo inicial.

## Disposición

- Barra superior en `space-indigo` con la marca «TramIA · Tramitación de expedientes asistida con IA», que lleva al buscador. Sin menú. En móvil, el subtítulo va debajo.
- Contenido centrado, con 1200 px de ancho máximo y márgenes de 32 px (16 en móvil).
- Cada pantalla empieza por su título y, a la derecha, su acción principal.
- Las pantallas interiores tienen encima del título un enlace para volver.
- El contenido va en hojas blancas con borde fino. Radio de 6 px en las hojas y 4 px en controles y avisos.

## Controles

| Elemento | Estilo |
|---|---|
| Botón principal | Fondo `baltic-blue`, texto blanco, 40 px de alto. Uno por pantalla |
| Botón secundario | Colores invertidos: fondo blanco, texto y borde `baltic-blue`. Misma altura. «Cancelar» es además más estrecho y con texto algo menor |
| Acción menor | Enlace subrayado en `cerulean` («Quitar filtros», «Volver») |
| Campo | Etiqueta encima, borde `#5f7d93`, 40 px de alto |
| Desplegable | `mat-select`: la lista es de la aplicación, no la del sistema. La opción elegida, sobre `papaya-whip` |
| Fecha | Se teclea como `dd/mm/aaaa` o se elige en un calendario en español que empieza en lunes |
| Fichero | Botón secundario «Elegir fichero» y el nombre del elegido |
| Campo obligatorio | Asterisco rojo junto a la etiqueta, explicado una vez sobre el formulario |
| Campo opcional | «(opcional)» junto a la etiqueta |
| Foco | Contorno de 3 px en `cerulean`; en `bright-amber` sobre la barra |

Ningún control deja que el navegador ponga sus textos o su aspecto, porque saldrían en su idioma y fuera de estilo.

## Formularios

- Una hoja por formulario, dividida en secciones: título y explicación a la izquierda, campos a la derecha. En pantallas estrechas, una columna.
- El error va debajo de su campo, que se marca con borde rojo. Al enviar, un resumen encima del formulario enlaza a cada campo y recibe el foco.
- Los importes van alineados a la derecha, con «€».

## Tablas

- Cabecera gris muy clara con línea inferior `powder-blue`; filas separadas por líneas finas.
- El identificador va en la primera columna y es el enlace al detalle.
- La fase se muestra con su nombre y un indicador de cuatro pasos.
- Encima, el total de resultados y el criterio de orden.
- Por debajo de 640 px, cada fila pasa a ser una ficha con sus etiquetas.

## En Angular Material

Material genera los tonos a partir de un color base. Para que salgan los valores de esta guía hay que fijarlos con `theme-overrides`, igual que los radios.
