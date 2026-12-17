# Fase H: informes y dashboard

Mismo ciclo de trabajo: cada punto se explica aquí con detalle cuando se pide y se implementa cuando se confirma.

## Seguimiento

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| H1 | Filtro por texto y fechas en el histórico de ejecuciones | Hecho | 16/12/2026 | 308 en verde | Probado también con PostgreSQL |
| H2 | PDF básico de cualquier ejecución | Hecho | 16/12/2026 | 326 en verde | Probado en la imagen de producción |
| H3 | PDF avanzado con diseño visual por lista | Pendiente | | | |
| H4 | Excel (XLSX) de una ejecución | Pendiente | | | |
| H5 | Dashboard de indicadores con filtros | Pendiente | | | |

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

Añadido el 16/12/2026. Se explicará con detalle cuando se pida.

El administrador diseña, para cada lista, cómo sale su PDF: arrastra las partes de la lista (título, cabeceras, fases, items, observaciones, fotos, textos fijos...) a una hoja que simula un A4 y coloca cada una en el punto que quiera. Las ejecuciones de una lista con diseño ofrecen "PDF avanzado" además del básico.

### Por decidir al explicarlo

- Qué pasa cuando el contenido no cabe en el hueco (observaciones largas, muchas unidades de un elemento): recortar, reducir la letra o seguir en otra página.
- Cuántas páginas puede tener el diseño.
- Qué ocurre con el diseño cuando la lista cambia de versión.
- Si el diseño se puede copiar a otra lista o partir del de la plantilla.

Es el punto más grande de la fase; al explicarlo se verá si conviene dividirlo.

## Comprobaciones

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
