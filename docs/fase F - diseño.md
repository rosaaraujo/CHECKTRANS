# Fase F: cambios de diseño

## Seguimiento

| Punto | Descripción | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| F1 | Ejecución e inspección en móvil | Hecho | 14/12/2026 | 245 en verde; probado en el navegador a 375, 390 y 1280 px | Sin cambios de base de datos; falta probarlo en un móvil real |
| F2 | Constructor visual de plantillas y listas | Hecho | 14/12/2026 | 251 en verde | Probado en el navegador a 1280 y 375 px; el arrastre, con eventos simulados: falta probarlo con ratón |
| F3 | Edición en el constructor | Hecho | 14/12/2026 | 258 en verde | Probado en el navegador a 1280 y 375 px; el arrastre, con eventos simulados: falta probarlo con ratón |
| F4 | Colores e iconos | Hecho | 14/12/2026 | 263 en verde | Probado en el navegador a 1200 y 390 px |
| F5 | Items de tipo foto | Hecho | 14/12/2026 | 269 en verde | Probado en el navegador a 390 px con imágenes generadas; cámara comprobada en un móvil |
| F6 | Items de tipo GPS | Hecho | 14/12/2026 | 277 en verde | Probado en el navegador a 390 px con la ubicación simulada; en un móvil, por HTTPS, con ubicación real |

## F1: ejecución e inspección en móvil

### Cómo se ve hoy

Medido el 14/12/2026 como inspector, en una pantalla de 375 px de ancho (algo más estrecha que un móvil de 6,1 pulgadas), con la lista de ejemplo.

- No hay desplazamiento horizontal y las tablas ya se convierten en tarjetas.
- Antes del formulario están los datos de la ejecución y la tabla de inspecciones, a cuatro datos por inspección: en la segunda inspección el formulario empieza casi dos pantallas más abajo.
- "Guardar" y "Completar" solo están al final: en esa inspección, a más de cuatro pantallas del principio.
- Cada item ocupa una tarjeta alta, con los rótulos "#", "Descripción", "Valoración" y "Observaciones" repetidos.
- Los campos miden 38 px de alto y los botones SI / NO / NA 31 px, por debajo de los 44 px recomendados para el dedo.

### Qué cambia

Solo por debajo de 768 px. En el ordenador las pantallas se ven como ahora.

- **Resumen compacto:** las inspecciones en una lista de una línea cada una (código, nombre y estado), plegada; la cabecera de la ejecución, reducida.
- **Ir a la inspección actual:** al abrir la ejecución, la pantalla baja sola hasta el formulario.
- **Acciones a mano:** "Guardar" y "Completar" fijos en la parte de abajo.
- **Items compactos:** número y descripción en una línea, respuesta debajo a todo el ancho, y observaciones plegadas hasta que se quieran escribir.
- **Controles grandes:** campos, desplegables y botones de al menos 44 px.
- **Listado de ejecuciones:** filtros plegados y tarjetas más cortas.

### Código

HTML de `execution/detail.html` y `execution/list.html`, `app.css` y un poco de JavaScript. Sin cambios en servicios ni en la base de datos.

### Fuera de F1

Funcionar sin conexión, fotos, instalar la aplicación en el móvil y las pantallas de plantillas, listas y usuarios.

### Tests y comprobación

Los tests de las pantallas comprueban que el formulario conserva sus campos y acciones. El diseño se comprueba en el navegador a 375 y 390 px, midiendo que no haya desplazamiento horizontal, el alto de los controles y que los botones estén visibles; falta probarlo en un móvil real.

### Notas de la implementación

- En móvil, los avisos de guardado y de error se muestran flotando arriba, para verlos sin salir del formulario.
- Las observaciones de un item que ya tiene texto aparecen abiertas.
- Los botones quedan fijos abajo mientras el formulario está en pantalla.

### Ajuste: entrada del inspector

Pedido el 14/12/2026 al probar F1: el inspector ve al entrar las listas que puede ejecutar y pulsa "Ejecutar" sin bajar.

- Para el rol `INSPECTOR`, "Listas" muestra una tarjeta por lista con nombre, código y el botón; si hay una ejecución en curso, el botón dice "Continuar".
- La búsqueda queda plegada en el móvil. Tocar el nombre abre el detalle.
- Ve todas las listas: asignar listas a inspectores es una fase posterior.
- Los demás roles ven el listado como antes.

### Ajuste: continuar o empezar de nuevo

Pedido el 14/12/2026: con una ejecución a medias, poder completarla o hacer una nueva desde el inicio.

- En "Listas disponibles" y en el detalle de la lista aparecen "Continuar" (o "Ejecutar Lista") y "Nueva desde el inicio", que pide confirmación.
- La ejecución anterior se conserva en curso y se puede abrir desde "Ejecuciones". "Continuar" abre siempre la más reciente.
- La nueva usa la versión actual de la lista.

## F2: constructor visual

### Qué hace

Una pantalla nueva para **crear** una plantilla o una lista arrastrando piezas, para el administrador.

- **Paleta** (izquierda): casillas con icono para cabecera (texto, número, fecha, opciones), fase, item (cada tipo), elemento y característica.
- **Lienzo** (derecha): donde se sueltan y van formando la plantilla o la lista.

### Comportamiento

- Cada pieza solo se puede soltar donde tiene sentido: items y elementos dentro de una fase, características dentro de un elemento, cabeceras y fases en el lienzo.
- Además de arrastrar, se puede **tocar la casilla** para añadirla. Sirve con ratón, teclado y pantalla táctil.
- Al soltar una pieza se piden en ella sus datos imprescindibles (código, nombre o descripción y, en las de opciones, las opciones).
- Arriba se indican el código y el nombre, y se guarda. Se valida igual que en el editor actual y los errores se muestran junto a la pieza.
- El editor actual se mantiene.

### Código

- Vanilla JS, sin librerías nuevas.
- Envía al servidor los mismos campos que el editor actual, así que no cambian los servicios ni la base de datos.

### Fuera de F2

Modificar plantillas o listas existentes, reordenar y mover piezas ya puestas y guardar como versión nueva (F3); colores e iconos a elegir (F4).

### Tests

La pantalla y sus permisos, y el guardado de una plantilla y una lista creadas desde ella. El arrastre se comprueba en el navegador.

### Notas de implementación

- `BuilderController` (`/builder`, solo `ADMIN`), vista `builder/form.html` y `builder.js`.
- El lienzo reutiliza las filas y `template-editor.js` del editor actual, así que conserva los botones de subir, bajar y eliminar.
- Las plantillas se crean con `ChecklistTemplateService.create` y las listas con `ChecklistService.createFromImport`.
- En el lienzo del constructor no hay botones de "Añadir": se añade solo desde la paleta (pedido el 14/12/2026). El editor actual los conserva.
- En el constructor, cada cabecera e item se muestra como: tipo con su icono, etiqueta (o descripción) y código, sin títulos encima y con el nombre dentro de la casilla.
- Cada fase va en un recuadro, con un bloque "Items" y otro "Elementos"; cada elemento agrupa sus características. Fases, elementos y características tampoco llevan títulos sobre las casillas.
- En pantallas anchas cada fila ocupa una sola línea, con obligatorio y botones incluidos, y letra más pequeña.
- Al tocar una casilla se añade en la última fase o elemento usado. Se accede con "Constructor visual" en Plantillas y en Listas.

## F3: edición en el constructor

### Qué hace

El constructor sirve también para **modificar** plantillas y listas ya creadas, y para mover sus piezas arrastrándolas. Sigue siendo solo para el administrador.

- En el detalle de una plantilla o lista, un botón "Constructor visual" la abre con todo su contenido ya colocado.
- Cada fila tiene un asa para arrastrarla: cabeceras, fases, items, elementos y características.
- Se puede reordenar y mover a otro sitio del mismo tipo: un item o un elemento a otra fase, una característica a otro elemento.
- Al guardar se crea una **versión nueva**. Las anteriores y las ejecuciones ya hechas no cambian. Sin cambios, no se crea ninguna.

### Comportamiento

- Las propiedades se cambian en la propia fila, como al crear.
- Los botones de subir, bajar y eliminar se mantienen, para táctil y teclado.
- Si otra persona ha guardado mientras tanto, no se sobrescribe: se avisa.
- En las listas, quitar algo obligatorio pide confirmación, como en el editor actual.
- El editor actual se mantiene.

### Código

- Vanilla JS, sin librerías nuevas.
- Se guarda con los mismos servicios que el editor actual: sin cambios en la base de datos.

### Fuera de F3

Colores e iconos a elegir (F4) y arrastrar con el dedo en pantallas táctiles (ahí se usan subir y bajar).

### Tests

Abrir y guardar una plantilla y una lista desde el constructor (versión nueva, sin cambios, conflicto y errores) y permisos. El arrastre se comprueba en el navegador.

### Notas de implementación de F3

- `/builder/template/{id}` y `/builder/list/{id}` abren y guardan con `update` de cada servicio; el acceso es "Constructor visual" en el detalle.
- Cada fila tiene un asa (`builder.js`). En pantallas táctiles o estrechas se oculta y se usan subir y bajar.

### Ajuste: partir de una plantilla

Pedido el 14/12/2026 al probar F3: en el constructor de listas, elegir una plantilla y que se cargue todo su contenido.

- El desplegable "Partir de una plantilla" (plantillas activas) llena el lienzo; se puede cambiar antes de guardar.
- La lista guardada recuerda la plantilla y su versión (`ChecklistService.createFromTemplateContent`), como al crearla desde "Nueva Lista".

## F4: colores e iconos

### Qué hace

Cada plantilla, lista y fase puede tener un **color** y un **icono**, para reconocerlas de un vistazo. Son opcionales.

### Comportamiento

- Se eligen en el constructor visual, de una paleta cerrada: 8 colores y unos 20 iconos relacionados con el transporte y las revisiones.
- El color se aplica como franja e icono, no como fondo del texto, para que todo se siga leyendo.
- Se ven en el listado de listas (también el del inspector), en el detalle de plantillas y listas, y en las inspecciones al ejecutar.
- Las listas creadas desde una plantilla los heredan y luego se pueden cambiar.
- Cambiarlos crea una versión nueva, como cualquier otro cambio. Las ejecuciones ya hechas conservan los suyos.
- El editor actual no los muestra, pero no los borra al guardar.

### API

El JSON de listas admite `color` e `icon` opcionales en la lista y en cada fase, y los devuelve. Un valor que no esté en la paleta se rechaza con un error. El JSON actual sigue valiendo.

### Base de datos

Script Flyway `V9` con las columnas nuevas, todas opcionales: lo que ya existe queda sin color ni icono y se ve como ahora.

### Fuera de F4

Colores o iconos para items, elementos y cabeceras, subir iconos propios y elegir un color libre.

### Tests

Guardado, herencia de plantilla a lista, versión nueva, conservación al usar el editor actual, API con valores válidos y no válidos, y la migración.

### Implementación

- `V9__colores_e_iconos.sql`: columnas `color` e `icon` en las versiones de plantilla y de lista, sus fases y las inspecciones.
- `domain/Appearance.java`: la paleta. `ContentRules` la valida e incluye color e icono en la comparación de cambios.
- Constructor: un botón en los datos generales y otro en cada fase abre el selector. El editor actual los conserva en campos ocultos.
- Además de lo explicado, se ven en el listado de plantillas, y el JSON de plantillas también los admite.

## F5: items de tipo foto

### Qué hace

Se añade el tipo de item **Foto** a plantillas y listas. Al ejecutar, se hace una foto o se elige una ya guardada, y queda adjunta a la inspección de la fase del item.

### Comportamiento

- En el constructor visual hay una casilla "Foto" en el grupo Item; el editor actual también ofrece el tipo. Las listas lo heredan de la plantilla.
- En la inspección el item tiene dos botones: "Hacer foto" (abre la cámara) y "Elegir foto" (galería o carpetas). En un ordenador ambos abren el selector de archivos.
- Una foto por item. Se puede cambiar o quitar mientras la inspección está abierta.
- La foto se sube al elegirla, sin esperar a "Guardar", para no perderla si el móvil recarga la página.
- El navegador la reduce antes de subirla (1600 px de lado mayor, JPEG), lo que además quita datos como la ubicación.
- Si el item es obligatorio, no se puede completar la inspección sin foto.
- En la inspección completada y en la consulta se ve una miniatura que se amplía al tocarla.
- Solo ven las fotos los usuarios con sesión; solo administradores e inspectores las añaden o quitan.

### Almacenamiento

En PostgreSQL, en una tabla propia (script Flyway `V10`), ligada al item de la ejecución. Así entran en la copia de seguridad de la base de datos y no hace falta otro volumen en el despliegue. La base de datos crecerá unos 200-500 KB por foto. El servidor solo admite imágenes JPEG de hasta 5 MB.

### API

El JSON de plantillas y listas admite `"itemType": "PHOTO"`. `GET /api/verEjecucion` devuelve en el item la dirección de la foto, que se descarga con la clave de la API.

### Fuera de F5

Varias fotos por item, fotos en cabeceras, elementos u observaciones, subir fotos por API, anotar sobre la foto y adjuntar documentos.

### Tests

Guardar el tipo en plantilla y lista, subir, cambiar y quitar, obligatorio al completar, rechazo de archivos no válidos, permisos por rol, inspección cerrada, API y la migración.

### Implementación

- `V10__fotos_de_inspeccion.sql`: tabla `checklist_execution_photos`. El valor del item es el número de su foto.
- `ChecklistExecutionService`: adjuntar, quitar y leer; `PhotoValidator` solo admite JPEG de hasta 5 MB y 6000 px de lado.
- Pantalla: `POST .../inspections/{id}/items/{itemId}/photo` (y `/delete`) para administradores e inspectores; `GET /executions/photos/{id}` con sesión.
- `execution.js` reduce la imagen y la sube sin recargar la página, así no se pierde lo que no se ha guardado.

## F6: items de tipo GPS

### Qué hace

Se añade el tipo de item **GPS** a las fases de plantillas y listas. Al ejecutar es un botón que, al pulsarlo, guarda la latitud y la longitud del lugar donde está quien lo pulsa.

### Comportamiento

- Casilla "GPS" en el grupo Item del constructor; el editor actual también ofrece el tipo. Las listas lo heredan de la plantilla.
- En la inspección, el botón "Coger ubicación" pide permiso al navegador, obtiene la posición y la guarda al momento.
- Se muestran latitud, longitud, precisión en metros y un enlace para verla en un mapa (OpenStreetMap, que recibe las coordenadas al abrirlo).
- Se puede repetir o quitar mientras la inspección está abierta. No se puede escribir a mano.
- Si el item es obligatorio, no se puede completar la inspección sin ubicación.
- Si se deniega el permiso o no hay señal, se muestra el motivo.

### Requisito: HTTPS

Los navegadores solo dan la ubicación a páginas con HTTPS (o `localhost`). Por `http://192.168.1.21:8080` el botón no funcionará en el móvil. Para probarlo, F6 añade un acceso HTTPS en la red local con un certificado propio, que el móvil avisa la primera vez; hay que comprobar en el móvil que con él da la ubicación. En la publicación lo resuelve G3.

### Datos y API

El valor se guarda en el item de la ejecución (latitud, longitud y precisión). Script Flyway `V11` para admitir el tipo en las plantillas. El JSON de plantillas y listas admite `"itemType": "GPS"`, y `GET /api/verEjecucion` devuelve las coordenadas.

### Fuera de F6

Mapas dentro de la aplicación, seguimiento del recorrido, captura automática, GPS en cabeceras o elementos y enviar la ubicación por API.

### Tests

Tipo en plantilla y lista, guardar, repetir y quitar, coordenadas no válidas, obligatorio al completar, permisos por rol, inspección cerrada, API y la migración.

### Implementación

- `V11__items_gps.sql`: admite el tipo `GPS` en los items de plantilla. El valor del item es `latitud,longitud,precisión`.
- `ChecklistExecutionService`: guardar y quitar la ubicación; el valor enviado con el formulario se ignora.
- Pantalla: `POST .../items/{itemId}/location` (y `/delete`), para administradores e inspectores.
- HTTPS local: `LocalHttpsConfig` abre el puerto 8443 si existen `certs/local.crt` y `certs/local.key`. `certs/` no se sube al repositorio.

### Probar en el móvil

1. `sh scripts/certificado-local.sh 192.168.1.21` (la IP del ordenador), en Git Bash.
2. `docker compose up -d --build`
3. En el móvil, `https://192.168.1.21:8443`, y aceptar el aviso del certificado.

Las cookies no distinguen el puerto: tras entrar por HTTPS, el mismo navegador puede no dejar entrar por `http://` hasta borrar los datos del sitio.

## Comprobaciones

F1, 14/12/2026, como inspector con la lista de ejemplo:

- A 375 y 390 px no hay desplazamiento horizontal; campos y botones miden 44 px o más.
- Al abrir la ejecución se ve directamente la inspección actual, con "Guardar" y "Completar" abajo.
- Guardar, añadir una observación y completar funcionan.
- A 1280 px las pantallas se ven como antes.
- El inspector entra en "Listas disponibles": a 375 px se ven cuatro botones sin bajar, y "Ejecutar" abre directamente la inspección.
- Con una ejecución en curso, "Nueva desde el inicio" confirma y abre otra; la anterior sigue en curso.
- F2: arrastrar (simulado) y tocar colocan cada pieza solo donde corresponde; al guardar sin datos se marcan los campos.
- F2: se crearon una plantilla y una lista desde el constructor. A 375 px no hay desplazamiento horizontal.
- F3: en una lista se reordenó un item, se pasó otro y un elemento a otra fase y se cambió el orden de las fases (arrastre simulado); al guardar quedó la versión 2.
- F3: guardar sin cambios dice "No había cambios que guardar".
- Constructor de listas: al elegir una plantilla se cargan cabeceras, fases, items y elementos, y la lista guardada muestra su "Plantilla base".
- F4: plantilla creada en el constructor con color e icono en la plantilla y en la fase; la lista creada desde ella los hereda.
- F4: se ven en el detalle de plantilla y lista, en el listado de listas y en la inspección al ejecutar; a 390 px sin desplazamiento horizontal.
- F5: lista con un item "Foto" creada en el constructor; al ejecutar se sube una imagen (reducida a 1600 px), se amplía, se quita y se pone otra.
- F5: lo escrito sin guardar se conserva al subir la foto; la inspección completada muestra la miniatura; a 390 px sin desplazamiento horizontal.
- F5, 14/12/2026: en un móvil, "Hacer foto" no mostraba miniatura. Se añade el estado de la subida, los errores visibles y el aviso si la página se recarga al volver de la cámara; no se guarda ni completa mientras sube. Confirmado en el móvil.
- F6: lista con un item "GPS" creada en el constructor; con la ubicación simulada se ve el mensaje de permiso denegado, se guarda, y la inspección completada muestra las coordenadas y el enlace al mapa.
- F6: la aplicación responde por HTTP y por HTTPS a la vez con un certificado de prueba.
- F6, 14/12/2026: en un móvil, por `https://` en el puerto 8443, da la ubicación real. Con el puerto 8080 sale `ERR_SSL_PROTOCOL_ERROR`.
