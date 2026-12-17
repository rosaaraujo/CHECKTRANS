# Fase H: informes y dashboard

Mismo ciclo de trabajo: cada punto se explica aquí con detalle cuando se pide y se implementa cuando se confirma.

## Seguimiento

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| H1 | Filtro por texto y fechas en el histórico de ejecuciones | Hecho | 16/12/2026 | 308 en verde | Probado también con PostgreSQL |
| H2 | PDF básico de cualquier ejecución | Hecho | 16/12/2026 | 326 en verde | Probado en la imagen de producción |
| H3 | PDF avanzado con diseño visual por lista | Hecho (H3.1 a H3.4) | 16/12/2026 | 356 en verde | Scripts Flyway V12 a V14 |
| H4 | Excel (XLSX) con las ejecuciones marcadas en el histórico | Hecho | 16/12/2026 | 362 en verde | Probado con 200 ejecuciones |
| H5 | Dashboard de indicadores con filtros | Hecho | 16/12/2026 | 371 en verde | Solo administradores y consulta; V15 con índices |

La firma, el logo y los demás tipos nuevos se añaden a estos informes en la Fase K.

## H1: filtro por texto y fechas en el histórico

Objetivo: encontrar una inspección por lo que se escribió en ella, por ejemplo una matrícula.

### Situación actual

La pantalla "Ejecuciones" filtra por inspector y por estado. No se puede buscar por la lista ni por lo rellenado: hay que recorrer las páginas.

### Qué hace

Campo nuevo "Texto", junto a los dos actuales. Encuentra las ejecuciones que lo contienen en:

- el código o el nombre de la lista;
- los datos de las cabeceras (matrícula, cliente, conductor...);
- las respuestas escritas o elegidas en los items (texto, número y opciones);
- las observaciones de items y fases.

Campos "Desde" y "Hasta" (añadidos el 16/12/2026): filtran por el día en que se inició la ejecución, los dos incluidos. Se puede rellenar solo uno.

### Comportamiento

- Texto, inspector, estado y fechas se combinan: se muestran las que cumplen todo.
- No distingue mayúsculas ni acentos: "camion" encuentra "Camión".
- Encuentra trozos: "1234" encuentra "1234 ABC". Los espacios cuentan: "1234ABC" no encuentra "1234 ABC".
- `%` y `_` se buscan como texto, no como comodines. Se corrige también en el filtro de inspector.
- Busca en lo que se rellenó, no en las preguntas: si no, "frenos" encontraría todas las ejecuciones de esa lista.
- Los filtros se conservan al cambiar de página, y "Limpiar" los quita.
- Si "Desde" es posterior a "Hasta", la pantalla lo dice.
- En el móvil va dentro del botón "Filtros".
- Lo usan todos los roles que ya ven el histórico.

### Código

- `ChecklistExecutionRepository.search`: parámetros nuevos, con `exists` sobre cabeceras, items y fases, para no repetir ejecuciones.
- `SearchText`: prepara el texto (acentos, mayúsculas y comodines).
- `ExecutionFilterDTO`: los cinco filtros juntos, en el servicio y el controlador.
- `execution/list.html`: los campos y los enlaces de las páginas.
- No cambia la base de datos: no hay script Flyway.

### Fuera de H1

Buscar en respuestas SI-NO-NA, fechas, fotos, ubicaciones y elementos de fase; filtrar por la fecha de fin; resaltar dónde aparece el texto; búsqueda por API (I3).

### Tests

Cada lugar donde busca, mayúsculas y acentos, comodines, combinación con inspector y estado, fechas con los extremos incluidos, fecha no válida, sin repetidos con varias coincidencias, paginación con el texto y pantalla sin resultados.

## H2: PDF básico de una ejecución

Objetivo: descargar cualquier ejecución en un documento para guardarlo, imprimirlo o enviarlo. El diseño es fijo, igual para todas las listas; el diseño a medida es H3.

### Qué hace

- Botón "PDF básico" en la ejecución y en cada fila del histórico.
- En todas las ejecuciones (decisión del 16/12/2026). Si está en curso, el PDF lleva un aviso visible de que no es definitivo, la inspección actual sale con lo guardado y las siguientes como pendientes.
- Lo pueden descargar todos los roles que ya ven la ejecución.
- Nombre del archivo: código de la lista, número de ejecución y fecha (`LST-CAMION_15_2026-12-16.pdf`).

### Contenido

A4 vertical, en este orden:

1. Nombre de la lista como primer título y, debajo, las cabeceras rellenadas (matrícula, conductor...). En curso, el aviso va entre los dos.
2. Cada fase: inspector, fecha, quién la completó, tabla de items (descripción, resultado y observaciones), elementos y observaciones.
3. Pie: código y versión de la lista, número de ejecución, fecha de generación y "Página X de Y".

El 16/12/2026 se quitó la tabla inicial con los datos de la ejecución (estado, avance, inicio, fin y resumen de SI, NO y NA), a petición. El PDF no indica si la ejecución está completada, aprobada o rechazada.

Colores: SI en verde, NO en rojo y NA en gris, siempre con el texto escrito, para que se entienda impreso en blanco y negro.

### Fotos y ubicaciones

- **Fotos:** dentro del PDF, pequeñas junto a su item y más grandes en un anexo final con su descripción.
- **Ubicación:** miniatura del mapa de OpenStreetMap con un marcador en el punto, coordenadas, precisión y enlace (miniatura pedida el 16/12/2026). Si el servidor de mapas no responde, el PDF sale sin la miniatura.
- **Privacidad:** para obtener el mapa, el servidor pide a OpenStreetMap las imágenes de la zona. OpenStreetMap recibe la zona aproximada y la IP del servidor, ningún otro dato de la ejecución.

### Comportamiento

- Se genera en memoria al pedirlo y no se guarda en el disco ni en la base de datos. Las fotos y los mapas tampoco pasan por archivos temporales. Si la inspección se reabre y cambia, el siguiente PDF sale actualizado; por eso lleva la fecha de generación.
- Un item sin respuesta aparece como "Sin respuesta".

### Código

- Librería: Flying Saucer con OpenPDF (LGPL), que convierte una plantilla Thymeleaf en PDF. Se descarta iText por las condiciones de su licencia.
- Plantilla propia `src/main/resources/pdf/basic.xhtml`, separada de la pantalla.
- `ExecutionPdfService` y `GET /executions/{id}/pdf`.
- `PhotoReducer`: las fotos de más de 1600 px de lado se reducen antes de incluirlas. Los PDF se generan de uno en uno. Las dos cosas limitan la memoria.
- `PdfImageUserAgent`: el documento solo puede cargar las fotos y los mapas ya preparados y la hoja de estilos de la librería, nunca direcciones externas.
- `MapTileClient` y `MapThumbnailService`: descargan y componen el mapa. Cada imagen del mapa se recuerda en memoria 7 días (máximo 200), como piden las normas de OpenStreetMap, y se muestra su atribución. Límite de 4 segundos por imagen; tras el primer fallo no se piden más para ese PDF.
- Propiedades `checktrans.map.tile-url` (vacía, desactiva los mapas) y `checktrans.map.user-agent`, el nombre con el que la aplicación se identifica ante OpenStreetMap.
- Una foto dañada o borrada sale como "Foto no disponible" y no impide crear el PDF.
- Letra (Liberation Sans) incluida en la aplicación, para que salgan bien los acentos y no dependa de las del servidor.
- No cambia la base de datos: no hay script Flyway.

### Fuera de H2

Diseñar el formato (H3); firma, logo y tipos nuevos (Fase K); varios a la vez; enviarlo por correo (J2); descargarlo por API (Fase I); guardar cada PDF generado.

### Tests y comprobación

Contenido del PDF por texto (acentos, colores de resultado, sin respuesta, elementos), fotos y ubicación, nombre del archivo, ejecución en curso o inexistente, permisos por rol y textos con caracteres especiales. A mano, en la imagen Docker de producción: aspecto, saltos de página, fotos y memoria.

## H3: PDF avanzado

Objetivo: que el administrador decida cómo sale el PDF de cada lista, colocando sus partes sobre una hoja A4. El PDF básico sigue disponible para todas.

### Subfases

Cada una se pide, se prueba y se confirma por separado.

| Subfase | Contenido | Estado |
|---|---|---|
| H3.1 | Diseñador: hoja A4, paleta con las partes de la lista, arrastrar, mover, cambiar de tamaño, borrar y guardar | Hecho, 16/12/2026 |
| H3.2 | Generar el "PDF avanzado" con el diseño guardado y vista previa desde el diseñador | Hecho, 16/12/2026 |
| H3.3 | Propiedades de cada pieza y textos e imágenes fijos | Hecho, 16/12/2026 |
| H3.4 | Copiar el diseño a otra lista y avisos al cambiar la versión de la lista | Hecho, 16/12/2026 |

### El diseñador

- Pantalla nueva, "Diseño del PDF", en cada lista. Solo para administradores.
- A la izquierda, la paleta; en el centro, la hoja A4 a escala con cuadrícula; a la derecha, las propiedades de la pieza elegida.
- Las piezas se arrastran a la hoja, se mueven y se estiran desde las esquinas. Se ajustan a una cuadrícula de 5 mm, que se puede desactivar. La posición y el tamaño también se pueden escribir en milímetros.
- Botón "Empezar con un diseño automático", que coloca todas las partes en orden, para no partir de una hoja vacía.
- Pensado para ordenador. Descargar el PDF funciona en cualquier dispositivo.

### Piezas

- **Datos sueltos:** nombre y código de la lista, versión, número, estado, inicio y fin de la ejecución, cada cabecera, el inspector, la fecha y las observaciones de cada fase.
- **Items sueltos:** la respuesta de un item, con o sin su descripción y sus observaciones. Las fotos y los mapas ocupan el hueco que se les dé, sin deformarse.
- **Bloques:** la tabla completa de una fase o la de un elemento.
- **Fijas:** texto, línea, recuadro e imagen.

### Propiedades

Tamaño de letra, negrita, color, alineación, borde, fondo y si se muestra la etiqueta delante del valor.

### Decisiones propuestas

1. **Contenido que no cabe:** se reducen a la vez la letra, las filas y las fotos, hasta 4 puntos. Si aun así no cabe, el hueco muestra el principio y "(completo en el PDF básico)".
2. **Páginas:** siempre una sola hoja (cambio pedido el 16/12/2026; antes, hasta 10 y hojas añadidas).
3. **Versiones:** el diseño es de la lista, no de una versión. Reconoce cada parte por su código. Una parte que ya no existe queda en blanco en el PDF y marcada en el diseñador; una parte nueva aparece en la paleta como "sin colocar".
4. **Copiar:** desde otra lista, conservando las piezas cuyos códigos coinciden. Las plantillas no llevan diseño.
5. **Ejecuciones en curso:** también se descargan, con el aviso de que no son definitivas en todas las páginas.
6. **Ejecuciones antiguas:** usan el diseño actual de la lista.

### Código

- Tabla `pdf_layouts`, una fila por lista, con el diseño en JSON (script Flyway V12), y su autoría.
- `PdfLayoutService`, controlador en `/checklists/{id}/pdf-layout` y `GET /executions/{id}/pdf/advanced`.
- Diseñador en Vanilla JS, sin librerías nuevas.
- El servidor valida el diseño: tipos de pieza conocidos, dentro de la hoja y con un máximo de piezas. No se admite HTML escrito por el usuario.
- Reutiliza del H2 la creación del PDF, las fotos, los mapas y los límites de memoria. El PDF tampoco se guarda.

### Riesgos

Alto. Lo más delicado es que lo que se ve en la pantalla coincida con el PDF: la letra será la misma en los dos y la vista previa generará el PDF real.

### Notas de H3.1

- El diseño se guarda en `pdf_layouts`, pero todavía no genera ningún PDF: eso es H3.2.
- Una sola página (`MAX_PAGES = 1`) y hasta 300 piezas. El diseño automático busca la letra más grande que sirve para todas las tablas y reparte entre ellas toda la altura de la hoja.
- Las piezas que se solapan se marcan en naranja y las que ya no existen en la lista, en rojo.
- Guardar la hoja vacía deja la lista sin diseño. Si dos personas editan a la vez, la segunda recibe un aviso al guardar.
- Añadido sobre lo explicado: botones "Deshacer" y "Vaciar", y aviso al salir con cambios sin guardar.

### Notas de H3.2

- `GET /executions/{id}/pdf/advanced`, para cualquier usuario. El botón "PDF avanzado" solo sale si la lista tiene diseño; sin diseño, la dirección responde 404.
- `POST /checklists/{id}/pdf-layout/preview`, solo para administradores: abre el PDF de la hoja tal como está en pantalla, sin guardarla. Usa la última ejecución terminada de la versión actual; si no hay ninguna, una de muestra sin respuestas.
- Cada pieza se mide antes de colocarla: 9,5 puntos (14 el nombre de la lista), bajando de medio en medio hasta 4. El PDF tiene siempre una hoja.
- Las fases de la ejecución se emparejan con las de la lista por su orden, porque sus códigos son distintos (`I-01`).
- El diseñador muestra la letra aproximada de cada pieza y marca en rojo las que no caben enteras. Al pulsar una parte de la paleta, se reduce si hace falta para entrar en el hueco libre.
- Solo se leen las fotos y los mapas que usa el diseño.
- `PdfRenderer` reúne la creación del PDF, común al básico y al avanzado.

### Notas de H3.3

- Cada pieza guarda su aspecto en `style`, dentro del JSON del diseño: letra máxima (4 a 40 puntos), negrita, color, alineación, borde, fondo y etiqueta visible. Los diseños anteriores siguen valiendo.
- La letra elegida es un máximo: si el contenido no cabe, se reduce igual que antes, porque el PDF tiene siempre una hoja.
- El borde usa el color de la pieza. Los resultados SI, NO y NA conservan sus colores.
- Piezas fijas: texto (hasta 2000 caracteres), línea, recuadro e imagen. Las líneas y los recuadros se pintan debajo de las demás y no cuentan como solape.
- Imágenes: PNG o JPG de hasta 5 MB y 20 por lista, en la tabla nueva `pdf_layout_images` (script Flyway V13). Se reducen a 1600 píxeles y conservan la transparencia. Al guardar el diseño se borran las que ya no usa.
- El servidor valida colores, tamaños y textos, y no admite HTML.
- El diseño automático sustituye toda la hoja, también los textos y las imágenes; lo avisa antes y se puede deshacer.

### Notas de H3.4

- La copia se pide desde la lista que recibe el diseño: se elige otra lista que ya tenga uno. Solo administradores.
- Se copian las partes con el mismo código (fase e item, cabecera o elemento), con su posición y su aspecto, y todas las piezas fijas. Las demás se descartan y se dice cuántas.
- La copia sustituye lo que hay en la hoja, pero no se guarda hasta pulsar "Guardar". Las imágenes se duplican: cada lista tiene las suyas.
- Cada diseño recuerda la versión de la lista con la que se guardó (script Flyway V14). Los diseños anteriores toman la versión que tenga la lista al aplicar el script.
- Si la lista cambia de versión y hay partes nuevas sin colocar o piezas que ya no existen, se avisa en el detalle de la lista (solo a administradores) y en el diseñador, donde las partes nuevas llevan la marca "Nueva". Al guardar el diseño, el aviso desaparece.
- No se avisa de un item nuevo si la tabla de su fase ya está en la hoja, porque sale solo. Una fase nueva se nombra una vez.

### Fuera de H3

Firma y logo como campos de la ejecución (Fase K); hoja horizontal u otros tamaños; varios diseños por lista; fórmulas o condiciones; diseñar desde el móvil.

### Tests y comprobación

Guardar y validar el diseño, permisos, piezas en su posición exacta dentro del PDF, contenido largo, partes borradas, copia entre listas y el PDF básico sin cambios. A mano: diseñar una hoja completa y comparar la pantalla con el PDF, en la imagen de producción.

## H4: Excel de varias ejecuciones

Objetivo: llevarse los datos de varias ejecuciones a una hoja de cálculo para filtrar, ordenar, sumar o comparar. El PDF sirve para leer, imprimir y enviar; el Excel, para trabajar con los datos.

Decisión del 16/12/2026: en el histórico, ya filtrado, se marcan las ejecuciones que se quieran y con todas se genera un único `.xlsx`.

### Marcar ejecuciones

- Casilla en cada fila del histórico y botón "Marcar esta página", que también las quita.
- Con más de una página de resultados, "Marcar las N filtradas".
- Barra con el número de marcadas, "Descargar Excel" y "Quitar marcas".
- Las marcas se conservan al cambiar de página y de filtro, para juntar búsquedas distintas, y se guardan solo en la pestaña del navegador. Tras descargar siguen puestas.
- Máximo de 200 ejecuciones por archivo. Si se supera, la pantalla lo dice y no genera nada.
- En la página de una ejecución, botón "Excel" que descarga solo esa.
- Para todos los roles que ya ven el histórico. En el móvil también.

### Hojas

1. **Ejecuciones:** una fila por ejecución, con número, lista, versión, estado, inicio, fin, total de SI, NO, NA y sin respuesta, y una columna por cada cabecera (matrícula, conductor...).
2. **Fases:** una fila por fase, con inspector, fecha, quién la completó y observaciones.
3. **Items:** una fila por item, con fase, código, descripción, resultado y observaciones.
4. **Elementos:** una fila por característica, con fase, elemento, unidad y valor. Solo si alguna ejecución los tiene.

Todas las filas llevan el número de ejecución y el código de la lista, para filtrar o cruzar las hojas. Filtros puestos y fila de títulos fija.

### Comportamiento

- Se pueden mezclar listas distintas. Las cabeceras con la misma etiqueta comparten columna; las que una lista no tiene quedan vacías.
- En curso también se incluyen: la columna de estado lo dice.
- Los números y las fechas se guardan como números y fechas de Excel, no como texto.
- SI en verde, NO en rojo y NA en gris, siempre con el texto escrito.
- Las fotos no se incluyen: el resultado dice "Foto adjunta". Para verlas están la pantalla y el PDF.
- Las ubicaciones salen con sus coordenadas y un enlace al mapa. No se pide nada a OpenStreetMap.
- Un texto que empieza por `=` se escribe como texto, nunca como fórmula.
- Si una ejecución marcada ya no existe, se omite; si no queda ninguna, se avisa.
- Se genera en memoria al pedirlo y no se guarda en el servidor.
- Nombre: `ejecuciones_2026-12-16.xlsx`; con una sola, como su PDF.

### Código

- Librería fastexcel (licencia Apache 2.0). Sustituye a Apache POI, la prevista, porque gasta mucha menos memoria y no usa archivos temporales.
- `ExecutionExcelService`, `ExcelSheet`, `GET /executions/excel?ids=` con los números marcados y `GET /executions/ids` para marcar todas las filtradas.
- `static/js/execution-selection.js` para las marcas.
- Los Excel se generan de uno en uno, para limitar la memoria.
- Anchos de columna fijos, para no depender de las letras instaladas en el servidor.
- No cambia la base de datos: no hay script Flyway.

### Fuera de H4

Fotos dentro del Excel, gráficos (H5), elegir columnas, importar desde Excel, descarga por API (Fase I) y tipos nuevos (Fase K).

### Tests y comprobación

Contenido de cada hoja con una y varias ejecuciones, listas mezcladas, números y fechas con su tipo, textos que parecen fórmulas, acentos, sin respuesta, en curso, ejecuciones inexistentes, ninguna marcada, más del máximo y permisos por rol. A mano, en la imagen Docker de producción: marcar en varias páginas y filtros, abrir el archivo, móvil y memoria con 200 ejecuciones.

## H5: dashboard de indicadores

Objetivo: ver de un vistazo cómo van las inspecciones, qué falla más y qué está sin terminar, sin abrir las ejecuciones una a una ni exportarlas.

### Situación actual

El histórico muestra ejecuciones sueltas y el Excel permite calcular, pero no hay ninguna pantalla con totales. "Inicio" lleva a las listas.

### Qué hace

Pantalla nueva "Indicadores" en el menú. "Inicio" sigue igual.

Filtros, que se aplican a toda la pantalla:

- Desde y Hasta, por la fecha de inicio de la ejecución, como en el histórico. Al entrar, los últimos 30 días. Atajos: 7 días, 30 días y este año.
- Lista.
- Inspector.

### Indicadores

1. **Cifras principales:** ejecuciones, en curso, completadas pendientes de aprobar, aprobadas, rechazadas, ejecuciones con algún NO y porcentaje de conformidad.
2. **Evolución:** ejecuciones por día, semana o mes, según la duración del periodo, separando las que tienen algún NO.
3. **Items con más NO:** los 10 primeros, con su lista, cuántas veces han salido NO y sobre cuántas respuestas.
4. **Por lista:** ejecuciones, SI, NO, NA y conformidad.
5. **Por inspector:** fases completadas y NO encontrados.
6. **Sin terminar:** las 10 ejecuciones en curso más antiguas, con los días que llevan abiertas y enlace para abrirlas.

### Cómo se calculan

- Conformidad = SI / (SI + NO). Los NA y los items sin respuesta no cuentan. Sin respuestas SI o NO se muestra "-", no 0 %.
- Los items de una lista se agrupan por el código de la fase y del item aunque cambie la versión; se muestra la descripción más reciente.
- Con filtro de inspector cuentan las ejecuciones en las que participó y, de sus respuestas, solo las de sus fases.
- Los nombres de inspector se agrupan sin distinguir mayúsculas ni acentos, como en los filtros del histórico.
- "Por inspector" mide trabajo hecho, no calidad: encontrar muchos NO no significa trabajar mal. La pantalla lo dice.
- Las cifras de estado enlazan al histórico con los mismos filtros.

### Código

- `DashboardService`, `DashboardRepository` (consultas con totales, sin cargar las ejecuciones), DTOs y `GET /dashboard`.
- Gráficos en SVG y HTML generados por la plantilla, sin librerías nuevas. Cada dato aparece también escrito.
- Nada se guarda: se calcula al abrir la pantalla.
- No cambian las entidades. Si las consultas son lentas con muchos datos, un script Flyway con índices.

### Decidido

Lo ven administradores y usuarios de consulta, porque compara el trabajo de los inspectores. Un inspector no ve el menú y recibe "No tiene permiso" si escribe la dirección.

### Cómo quedó

- `V15__indices_de_ejecuciones.sql`: índices por fecha de inicio, lista, ejecución y fase. Solo índices, sin cambios en los datos.
- El histórico tiene un filtro nuevo por lista, necesario para que las cifras enlacen a las mismas ejecuciones. También vale para marcar y sacar el Excel.
- Evolución: por día hasta 31 días, por semana hasta 6 meses, por mes hasta 3 años y por año a partir de ahí.
- Una ejecución guarda la fase por su posición, no por su código: el código se toma de la versión de la lista con la que se hizo. Así un item se sigue sumando aunque su fase cambie de sitio.
- "Sin terminar" no depende de las fechas, solo de la lista y el inspector: lo más antiguo suele quedar fuera del periodo.
- Los porcentajes parciales no se redondean a 0 % ni a 100 %.
- En el móvil, "Por lista" muestra ejecuciones, NO y conformidad.

### Fuera de H5

"Tipo de transporte", previsto en el plan, porque ese dato no existe: se usa la lista. Tiempos medios de inspección (una ejecución puede quedarse abierta o reabrirse y el dato engaña), comparación con el periodo anterior, exportar el dashboard, elegir los indicadores, avisos automáticos (Fase J) y API (Fase I).

### Tests y comprobación

Cada cifra con datos conocidos, límites del periodo, filtros combinados, versiones distintas de una lista, sin datos, división por cero, nombres con acentos y permisos por rol. A mano, en la imagen Docker de producción con miles de ejecuciones: tiempos, ordenador y móvil, y cifras contrastadas con el Excel.

## Comprobaciones

H5, 16/12/2026, en la imagen Docker de producción limitada a 768 MB, con PostgreSQL 16, 5.003 ejecuciones y 492.192 items de tres listas en dos años:

- Tiempos: 0,2 s con 30 días (215 ejecuciones) y entre 0,5 y 1,5 s con un año o con todo.
- Ejecuciones, estados, ejecuciones con algún NO y conformidad iguales a un recuento hecho aparte con SQL. No se contrastó con el Excel.
- Las 15 cifras enlazadas de tres combinaciones de filtros dan el mismo número de ejecuciones en el histórico.
- Ordenador y móvil de 390 px sin desplazamiento horizontal; detalle al pasar por una columna del gráfico.
- Fechas extremas, lista inexistente e inspector con símbolos, sin errores.

H4, 16/12/2026, en la imagen Docker de producción limitada a 768 MB, con PostgreSQL 16 y 206 ejecuciones de dos listas:

- 200 ejecuciones en un archivo: 25.036 items, 1 MB y unos 3 s. Cinco descargas seguidas sin errores ni falta de memoria.
- El archivo se abre en Excel y en LibreOffice, con números, fechas, filtros y títulos fijos.
- Marcar una, la página y las filtradas, cambiar de filtro y de página conservando las marcas, pasar del máximo, quitar las marcas y pedir ejecuciones que ya no existen.
- A 390 px la barra se queda arriba al desplazarse. Se corrigió que, con muchas páginas, los números ensanchaban la pantalla.

H3.4, 16/12/2026, en la imagen Docker de producción con PostgreSQL 16 y dos listas:

- Copiar el diseño de una lista con logotipo a otra más corta: 6 piezas copiadas y 2 descartadas, con su propia copia de la imagen, y se guarda bien.
- Cambiar una cabecera crea la versión 2: el aviso sale en el detalle y en el diseñador, con la parte nueva marcada y la antigua como "Ya no existe". Al guardar, desaparece.
- El script V14 rellena la versión de un diseño que ya existía.

H3.3, 16/12/2026, en la misma imagen, con la lista de 34 items:

- Hoja con logotipo transparente sobre un recuadro de color, título a la derecha, texto de dos líneas, línea de color, cabeceras con borde y observaciones con fondo y sin etiqueta: el PDF coincide con el diseñador, en 1 hoja y 3,5 s.
- Escribir un valor y pulsar otra pieza aplica el cambio a la primera, y "Deshacer" lo devuelve.
- Sin comprobar a mano: la ventana de elegir el archivo, que en la prueba se sustituyó por una imagen creada en la página.

Cambio a una sola hoja, 16/12/2026, en la misma imagen:

- Lista de 34 items, con foto, mapa y 3 unidades: de 3 páginas pasa a 1, con las tablas a 6 y 7 puntos y todo su contenido.
- Lista de 128 items en 10 fases y 40 cabeceras: 1 página en 2,8 s. Diez tablas no caben enteras; el diseñador lo avisa y el PDF remite al básico.
- 20 descargas en tandas de 10, sin errores; la más lenta, 6,5 s.

H3.2, primera versión con hojas añadidas, 16/12/2026, en la imagen Docker de producción limitada a 768 MB, con PostgreSQL 16:

- Diseño de 11 piezas con foto de 12 megapíxeles, mapa real y una tabla de 30 items: 3 páginas en 3,7 s, contando la consulta del mapa. Las piezas salen en la posición del diseñador, y las fotos y los mapas no se deforman.
- 20 descargas en tandas de 10, sin errores; la más lenta, 7 s. No quedan archivos PDF en el servidor.
- Ejecución en curso: lleva el aviso y las fases siguientes salen como pendientes.
- Corregido durante la prueba: error al poner una foto dentro de la tabla de una fase, columnas de igual ancho, hojas añadidas cortadas por la derecha, imágenes pegadas al texto y falta del número de página.
- A 390 px, los botones miden 44 px y no hay desplazamiento horizontal.
- Sin comprobar: que la vista previa se abra en otra pestaña, porque el navegador de pruebas las bloquea. Su respuesta sí está comprobada.

H3.1, 16/12/2026, en la imagen Docker de producción con PostgreSQL 16 y una lista de 37 items:

- Las 12 migraciones se aplican. El diseño automático coloca 9 piezas sin solaparlas.
- Con el ratón: arrastrar desde la paleta, mover y estirar, con ajuste a 5 mm. Con el teclado, 1 mm por pulsación. Deshacer devuelve cada paso.
- Guardar y volver a abrir conserva las 11 piezas. Tras quitar una cabecera de la lista, su pieza sale como "Ya no existe".
- Corregido durante la prueba: la hoja se desplazaba al desaparecer el mensaje superior.
- A 390 px avisa de que está pensado para ordenador y no hay desplazamiento horizontal.

H2, 16/12/2026, en la imagen Docker de producción limitada a 768 MB, con PostgreSQL 16:

- Ejecución completada de 37 items, 3 unidades de un elemento, ubicación y 2 fotos de 12 megapíxeles: 4 páginas, 0,8 MB. La cabecera de la tabla se repite al cambiar de página y las fotos conservan sus proporciones.
- Ejecución en curso: sale con el aviso y las fases siguientes como pendientes.
- Con las fotos a tamaño original, 8 descargas simultáneas agotaban la memoria (7 errores 500). Tras reducir las fotos y generar de uno en uno, 20 descargas en dos tandas de 10 terminan sin errores; la última de cada tanda espera unos 4 segundos.
- Mapa real de un lugar público (Puerta del Sol), con el marcador en su sitio: 1,2 s la primera vez y 0,2 s la segunda. Con un servidor de mapas que no responde, el PDF sale sin miniatura en 4,8 s. No quedan archivos PDF ni temporales de imágenes en el servidor.
- Sin entrar en la aplicación, redirige al login.
- A 390 px, los botones miden 44 px y no hay desplazamiento horizontal.

Limitación: los emojis no se imprimen, porque la letra no los incluye.

H1, 16/12/2026, en una aplicación aparte con PostgreSQL 16 y 12 ejecuciones:

- Por matrícula ("1205 abc") sale una; por "camion", "MAÑANA" o "REVISION" salen las que corresponden, con o sin acentos. `%` no encuentra nada.
- Una ejecución de las 23:59 entra al filtrar por su día. Una fecha no válida en la dirección da error 400.
- La segunda página conserva los filtros.
- A 390 px no hay desplazamiento horizontal, los campos miden 44 px y los filtros quedan abiertos cuando hay alguno puesto.
