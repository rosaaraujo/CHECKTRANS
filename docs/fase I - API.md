# Fase I: resto de la API

Permite que otras aplicaciones (un ERP, un programa de flotas, n8n, una app propia) consulten listas y ejecuciones y rellenen inspecciones sin entrar en las pantallas. Mismo ciclo de trabajo: cada punto se explica aquí con detalle cuando se pide y se implementa cuando se confirma.

## Seguimiento

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| I1 | Consultar y listar plantillas | Hecho | 16/12/2026 | 377 en verde | Probado en la imagen de producción |
| I2 | Consultar y listar listas | Hecho | 16/12/2026 | 384 en verde | Probado en la imagen de producción |
| I3 | Buscar ejecuciones y descargar sus informes | Hecho | 16/12/2026 | 390 en verde | Con descarga de PDF y Excel; probado en la imagen de producción |
| I4 | Rellenar y completar inspecciones | Hecho | 17/12/2026 | 400 en verde | Con fotos y GPS; probado en la imagen de producción |
| I5 | Documentación OpenAPI/Swagger | Hecho | 17/12/2026 | 409 en verde, 9 nuevos en `ApiDocsTest`; probado en la imagen de producción con PostgreSQL 16 | Sin cambios de base de datos; dependencia nueva `swagger-ui` |

## Punto de partida

Ya existe (Fases D, E y F), con la clave en la cabecera `X-API-Key`:

| Ruta | Qué hace |
|---|---|
| `POST /api/templates` | Crea una plantilla |
| `POST /api/checklists` | Crea una lista |
| `POST /api/crearEjecucion` | Inicia una ejecución con sus cabeceras |
| `GET /api/verEjecucion?id=` | Devuelve una ejecución completa |
| `GET /api/verFoto?id=` | Devuelve una foto |

Hoy otra aplicación tiene que conocer de antemano el id de la lista y los códigos de sus cabeceras, no puede buscar ejecuciones y no puede responder items: puede empezar una ejecución, pero no terminarla.

## Qué incluye cada punto

Rutas propuestas; se concretan al explicar cada punto.

### I1: plantillas

- `GET /api/templates`: listado por páginas, con filtro por nombre.
- `GET /api/templates/{id}`: contenido completo de la versión actual (cabeceras, fases, items y elementos), con la misma estructura que se usa para crearla: se puede leer, cambiar y volver a enviar como otra plantilla.

### I2: listas

- `GET /api/checklists`: listado por páginas, con filtro por código o nombre.
- `GET /api/checklists/{id}`: contenido de la versión actual. Da los códigos, tipos, opciones y campos obligatorios que hacen falta para `crearEjecucion`.

### I3: ejecuciones

- `GET /api/buscarEjecuciones`: los mismos filtros que el histórico (texto, lista, inspector, estado y fechas), por páginas. Devuelve un resumen; el detalle se pide con `verEjecucion`.
- Descargar el PDF básico, el PDF avanzado (si la lista tiene diseño) y el Excel de una o varias ejecuciones (H2 a H4), con los mismos límites que en pantalla. Se generan al pedirlos y no se guardan en el servidor.

### I4: rellenar y completar

- `POST /api/guardarInspeccion`: respuestas, observaciones y elementos de la inspección en curso, por **código** de item. Solo cambia lo que se envía.
- `POST /api/completarInspeccion`: la cierra y abre la siguiente; al cerrar la última, la ejecución queda completada.
- Fotos y ubicación GPS de los items que las piden.

Mismas reglas que en pantalla: solo la inspección en curso, sin obligatorios vacíos y con valores válidos para cada tipo. Es el punto más delicado, porque es el único que cambia datos existentes.

Aprobar, rechazar y reabrir quedan solo en la aplicación: los decide una persona.

### I5: documentación

Página que describe cada ruta, sus campos, errores y ejemplos, y archivo OpenAPI para importarla en Postman y otras herramientas. Solo para administradores con sesión iniciada. Va al final para describir la API ya terminada.

## Reglas comunes

- Las rutas actuales no cambian: lo que ya se use seguirá funcionando.
- Nombres: plantillas y listas continúan con `/api/templates` y `/api/checklists`; ejecuciones, con los nombres en español ya usados.
- Listados por páginas, con tamaño máximo.
- Errores con el formato actual: mensaje y errores por campo.
- JSON propio de la API, separado de las pantallas, para que un cambio de diseño no rompa a otras aplicaciones.
- No se prevén cambios en la base de datos.

## Seguridad

Hay una única clave y quien la tenga podrá leerlo y rellenarlo todo. Lo hecho por API queda registrado como `api`, sin distinguir qué aplicación fue; el inspector es el nombre que se envíe. Si se conectan varias aplicaciones convendrá una clave para cada una, con permiso de solo lectura o de escritura: no está en el plan y sería un punto aparte.

## Fuera de la Fase I

Modificar o borrar plantillas y listas, gestionar usuarios, avisar a otras aplicaciones cuando ocurre algo (webhooks, J3) y los tipos nuevos de la Fase K.

## I1 en detalle: consultar y listar plantillas

Objetivo: que otra aplicación sepa qué plantillas hay y lea el contenido de cada una. Solo lectura.

### `GET /api/templates`: listado

| Parámetro | Por defecto | Qué hace |
|---|---|---|
| `text` | vacío | Busca en código y nombre, sin distinguir mayúsculas ni acentos |
| `active` | `true` | `true`, solo activas; `false`, solo desactivadas; `all`, todas |
| `page` | 0 | Página, empezando por 0 |
| `size` | 20 | Plantillas por página, de 1 a 100 |

```json
{
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1,
  "items": [
    {
      "id": 3, "code": "CAMION", "name": "Revisión de camión", "description": "Antes de salir",
      "active": true, "version": 2, "versionDate": "2026-12-14",
      "createdAt": "2026-12-13T10:00:00", "updatedAt": "2026-12-14T09:30:00",
      "url": "/templates/3"
    }
  ]
}
```

Orden por código, siempre el mismo, para no repetir ni saltar plantillas al pasar de página. Una página que no existe devuelve `items` vacío. `color` e `icon` se incluyen si la plantilla los tiene.

### `GET /api/templates/{id}`: una plantilla

Los mismos datos del listado más `content`: cabeceras, fases, items y elementos de la versión actual, en su orden.

```json
{
  "id": 3, "active": true, "version": 2, "versionDate": "2026-12-14", "url": "/templates/3",
  "content": {
    "code": "CAMION", "name": "Revisión de camión",
    "headers": [ { "code": "MAT", "label": "Matrícula", "headerType": "TEXT", "required": true } ],
    "phases": [ { "code": "CAB", "name": "Cabina", "items": [], "elements": [] } ]
  }
}
```

`content` tiene exactamente el formato de `POST /api/templates`: cambiando el código se puede enviar tal cual para crear una copia. Va separado del resto porque ese `POST` rechaza los campos que no conoce. Los campos vacíos se omiten.

También se puede pedir una plantilla desactivada: `active` lo indica.

### Errores

Con el formato actual (`message` y `errors`): `400` si `page`, `size`, `active` o el id no son válidos; `401` sin clave o con una incorrecta; `404` si la plantilla no existe.

### Código

- `TemplateApiController` con las dos rutas; `ImportController` no cambia.
- DTOs propios de la API: `ApiPageDTO` (la página, que reutilizarán I2 e I3), el resumen y el detalle.
- `ChecklistTemplateService`: búsqueda con texto y estado; el contenido sale de `findContent`, que ya existe.
- `ApiExceptionHandler`: incluir el controlador nuevo.
- Sin cambios en pantallas ni en la base de datos.

### Cómo quedó

- `TemplateApiController`, `ApiPageDTO` (páginas, para I2 e I3), `TemplateViewDTO` y `ContentViewDTO` (contenido, reutilizable para listas).
- `InvalidParameterException`: parámetros fuera de rango, con el mismo mensaje que los de tipo incorrecto.
- El detalle repite `code`, `name` y `description` fuera de `content`, como en el listado.

### Fuera de I1

Versiones anteriores de una plantilla, modificar o desactivar por API y buscar por código exacto (basta con `text`).

### Tests y comprobación

Listado, páginas, límites, texto con acentos, activas y desactivadas, plantilla con varias versiones, contenido completo, errores y clave. Además, leer una plantilla, cambiarle el código y enviarla: la copia debe ser igual. A mano, en la imagen Docker de producción con PostgreSQL.

## I2 en detalle: consultar y listar listas

Objetivo: que otra aplicación encuentre una lista y sepa qué tiene que enviar para iniciar su ejecución y, con I4, rellenarla. Solo lectura.

### `GET /api/checklists`: listado

| Parámetro | Por defecto | Qué hace |
|---|---|---|
| `text` | vacío | Busca en código y nombre, sin distinguir mayúsculas ni acentos |
| `page` | 0 | Página, empezando por 0 |
| `size` | 20 | Listas por página, de 1 a 100 |

Sin filtro `active`: las listas no se desactivan, se borran si no tienen ejecuciones.

```json
{
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1,
  "items": [
    {
      "id": 2, "code": "LST-001", "name": "Camión 12", "version": 3,
      "headerCount": 4, "phaseCount": 2, "itemCount": 18,
      "template": { "id": 3, "name": "Revisión de camión", "version": 2 },
      "createdAt": "2026-12-13T10:00:00", "updatedAt": "2026-12-14T09:30:00",
      "url": "/checklists/2"
    }
  ]
}
```

Orden por código. `template` solo aparece si la lista se creó desde una plantilla; su versión es la que se copió, aunque la plantilla haya cambiado después. `color` e `icon`, si los tiene.

### `GET /api/checklists/{id}`: una lista

Los mismos datos más `content`, con las cabeceras, fases, items y elementos de la versión actual, en su orden. Es el formato de `POST /api/checklists` con contenido propio: cambiando el código se puede enviar para crear una copia. La copia no queda vinculada a la plantilla.

Es la versión que usará `crearEjecucion`. De `content` sale lo necesario para llamarlo:

| Dato de `headers` | Para qué |
|---|---|
| `code` | La clave que se envía en `headers` de `crearEjecucion` |
| `headerType` | `TEXT`, `NUMBER`, `DATE` (`aaaa-mm-dd`) o `SELECT` |
| `options` | Los valores admitidos en `SELECT`, uno por línea |
| `required` | Si hay que enviarlo obligatoriamente |

Si la lista cambia entre la consulta y `crearEjecucion`, la ejecución usa la versión nueva. `verEjecucion` indica en `checklist.version` cuál se usó.

### Errores

Como en I1: `400` con parámetros no válidos, `401` sin clave o con una incorrecta y `404` si la lista no existe.

### Código

- `ChecklistApiController` con las dos rutas; `ChecklistViewDTO` para el resumen y el detalle.
- Se reutilizan `ApiPageDTO` y `ContentViewDTO` de I1.
- `ChecklistService` y `ChecklistRepository`: búsqueda sin distinguir acentos y vista de una lista. La búsqueda de la pantalla "Listas" no cambia.
- `ApiExceptionHandler`: incluir el controlador nuevo.
- Sin cambios en pantallas ni en la base de datos.

### Fuera de I2

Versiones anteriores, modificar o borrar listas por API, los diseños de PDF y las ejecuciones de la lista (I3).

### Tests y comprobación

Listado, páginas, límites, texto con acentos, lista con y sin plantilla, varias versiones, lista sin contenido, errores y clave. Además, leer una lista, cambiarle el código y enviarla: la copia debe ser igual; y usar solo los datos leídos para iniciar una ejecución con `crearEjecucion`. A mano, en la imagen Docker de producción con PostgreSQL y listas grandes, para medir el tiempo del listado.

## I3 en detalle: buscar ejecuciones y descargar sus informes

Objetivo: que otra aplicación encuentre ejecuciones por matrícula, fechas o estado, y se lleve sus informes. Solo lectura.

### `GET /api/buscarEjecuciones`

Todos los filtros son opcionales y se combinan, como en el histórico:

| Parámetro | Qué hace |
|---|---|
| `text` | Busca en la lista, las cabeceras, las respuestas y las observaciones, sin distinguir mayúsculas ni acentos |
| `checklistId` | Solo las de esa lista |
| `inspector` | Ejecuciones en las que participó |
| `status` | `IN_PROGRESS`, `COMPLETED`, `APPROVED` o `REJECTED` |
| `from`, `to` | Día de inicio (`aaaa-mm-dd`), los dos incluidos |
| `page`, `size` | Como en I1 e I2: 20 por página, 100 como máximo |

```json
{
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1,
  "items": [
    {
      "id": 7, "status": "COMPLETED",
      "startDateTime": "2026-12-14T08:00:00", "endDateTime": "2026-12-14T08:25:00",
      "updatedAt": "2026-12-14T08:25:00",
      "checklist": { "id": 2, "code": "LST-001", "name": "Camión 12", "version": 1 },
      "headers": { "MAT": "1234ABC", "KM": "1500" },
      "inspectors": ["Ana López", "Luis Gómez"],
      "completedInspections": 3, "totalInspections": 3,
      "advancedPdf": true,
      "url": "/executions/7"
    }
  ]
}
```

Es un resumen: las respuestas se piden con `verEjecucion`. `headers` va por código, igual que en `crearEjecucion`, para reconocer el vehículo sin otra consulta. `advancedPdf` indica si la lista tiene un diseño de PDF.

Orden: de la más reciente a la más antigua. Si se crean ejecuciones mientras se recorren las páginas, alguna puede salir repetida.

### Descargas

| Ruta | Devuelve |
|---|---|
| `GET /api/descargarPdf?id=7` | PDF básico (H2) |
| `GET /api/descargarPdf?id=7&tipo=avanzado` | PDF avanzado (H3), si la lista tiene diseño |
| `GET /api/descargarExcel?ids=7,8,9` | Un Excel con esas ejecuciones (H4), de 1 a 200 |

Los mismos archivos y nombres que en pantalla. Se generan en cada petición y no se guardan en el servidor.

En pantalla, el Excel deja fuera sin avisar las ejecuciones que ya no existen. Por API se rechaza y se dice cuáles faltan, porque nadie revisa el archivo en ese momento.

### Errores

| Código | Cuándo |
|---|---|
| `400` | Filtro o `tipo` no válido, `from` posterior a `to`, Excel sin ejecuciones o con más de 200 |
| `401` | Sin clave o con una incorrecta |
| `404` | La ejecución no existe, la lista no tiene diseño de PDF avanzado o faltan ejecuciones del Excel |

Siempre en JSON, también cuando se pedía un PDF o un Excel.

### Código

- `ExecutionApiController`: las tres rutas nuevas, junto a las actuales.
- `ExecutionSummaryDTO` para el resumen y `ApiPageDTO` para las páginas.
- Se reutilizan la búsqueda del histórico, `ExecutionPdfService` y `ExecutionExcelService`.
- `ApiExceptionHandler`: errores del Excel, y respuesta siempre en JSON aunque se pida otro formato.
- Sin cambios en pantallas ni en la base de datos.

### Cómo quedó

- `FileResponse`: la descarga de archivos, común a las pantallas y a la API.
- `ExecutionExcelService.exportComplete`: comprueba que existen todas antes de generar el Excel. La pantalla sigue usando `export`.
- Una cabecera sin rellenar sale en `headers` con valor `null`.
- `completedInspections` y `totalInspections` cuentan también los datos de cabecera (I-00), igual que `verEjecucion`.
- Los errores de toda la API salen en JSON aunque se pida otro formato, si la petición llega a una de sus rutas.

### Fuera de I3

Varios PDF en un zip, Excel directamente desde un filtro (se busca primero y se envían los ids), guardar o enviar informes, los indicadores (H5) y avisar cuando cambia una ejecución (J3).

### Tests y comprobación

Cada filtro y combinados, páginas, límites, resumen con y sin cabeceras, ejecución sin terminar, descargas iguales que en pantalla, lista sin diseño, errores y clave. A mano, en la imagen Docker de producción con PostgreSQL y miles de ejecuciones: tiempos, memoria, apertura de los archivos y recorrido completo (crear, buscar por matrícula y descargar).

## I4 en detalle: rellenar y completar inspecciones

Objetivo: que otra aplicación pueda llevar una ejecución de principio a fin: crearla, rellenar cada inspección y cerrarla. Es el primer punto de la API que cambia ejecuciones ya iniciadas.

### `POST /api/guardarInspeccion`

```json
{
  "id": 7,
  "inspection": "I-01",
  "inspector": "Ana López",
  "observations": "Revisado en muelle 3",
  "items": {
    "LUCES": { "value": "SI" },
    "PRESION": { "value": "8.5", "observations": "Rueda trasera" },
    "LUGAR": { "location": { "latitude": 42.231, "longitude": -8.712, "accuracy": 12 } }
  },
  "elements": {
    "Extintor": { "quantity": 2, "units": [ { "Caducidad": "2027-05-01" }, { "Caducidad": "2026-11-30" } ] }
  }
}
```

- Solo `id` e `inspection` son obligatorios. `inspection` es el código de la inspección, el que devuelve `verEjecucion`.
- **Solo cambia lo que se envía.** Lo que falta queda como estaba; un valor `null` lo borra, también en fotos y ubicaciones.
- `headers` (código y valor) sirve para corregir los datos de cabecera si una persona ha reabierto esa inspección.
- `date` es la fecha de la inspección; si no se envía nunca, al completar se pone la del momento.
- Si algo no es válido no se guarda nada, y el error dice qué dato falla.
- Responde con la ejecución completa, como `verEjecucion`.

### `POST /api/adjuntarFoto?id=7&inspection=I-01&item=FOTO`

El cuerpo es la propia imagen, con `Content-Type: image/jpeg`. JPEG de hasta 5 MB y 6000 píxeles por lado, como en pantalla. Sustituye a la foto anterior del item.

### `POST /api/completarInspeccion`

```json
{ "id": 7, "inspection": "I-01" }
```

Cierra la inspección y abre la siguiente; al cerrar la última, la ejecución queda completada. Si faltan obligatorios, no la cierra y dice cuáles. Guardar y completar van por separado: se puede guardar varias veces y cerrar al final.

### Protecciones

- Solo se puede tocar la inspección en curso de una ejecución en curso.
- Se indica siempre qué inspección se quiere cambiar. Si un programa repite por error la petición de completar, recibe un `409` en lugar de cerrar la siguiente.
- Las peticiones sobre una misma ejecución, de la API o de la pantalla, se atienden de una en una.
- `updatedAt`, opcional en guardar y completar: si se envía el que devolvió la última lectura y la ejecución ha cambiado desde entonces, `409` y no se guarda nada. `verEjecucion` pasa a devolverlo.
- Queda registrado que la inspección la completó la API.

### Límite conocido: pantalla y API a la vez

La pantalla guarda el formulario entero. Si alguien tiene abierta una inspección mientras un programa la rellena, al guardar desde la pantalla se pierden los cambios del programa. No se cambia en I4: lo previsto es que cada ejecución la rellene una persona o un programa. Evitarlo exigiría avisar en la pantalla de que la ejecución ha cambiado.

### Errores

| Código | Cuándo |
|---|---|
| `400` | Código de item, cabecera o elemento desconocido, valor no válido, obligatorios sin rellenar o foto no válida |
| `401` | Clave ausente o incorrecta |
| `404` | No existe la ejecución o la inspección |
| `409` | La ejecución está cerrada, la inspección no es la que está en curso o ha cambiado desde la lectura |
| `415` | El contenido no es JSON o, en la foto, no es JPEG |

### Qué no cambia

- Las pantallas se ven y funcionan igual; las rutas actuales de la API, también, salvo el campo `updatedAt` añadido a `verEjecucion`.
- No hay cambios en la base de datos.

### Seguridad

Quien tenga la clave podrá rellenar y cerrar cualquier ejecución en curso, con el nombre de inspector que envíe. Una clave distinta por aplicación queda como punto aparte.

### Comprobaciones previstas

- Tests de cada tipo de item, elementos, cambios parciales, borrados, errores, orden de las inspecciones, repeticiones y `updatedAt`.
- En la imagen de producción: recorrido completo por la API, ver el resultado en pantalla y descargar su PDF.
- Dos peticiones a la vez sobre la misma ejecución.

### Cómo quedó

- `InspectionApiService` traduce los códigos a los datos de la pantalla y usa `ChecklistExecutionService`: las reglas son las mismas, no una copia.
- `InspectionPatchDTO` distingue lo que no se envía (no cambia) de lo que se envía con `null` (se borra).
- `ChecklistExecutionRepository.findForUpdate` bloquea la ejecución mientras se modifica, también desde la pantalla.
- Una foto o una ubicación se borran con `"value": null`; la ubicación, también con `"location": null`.
- Si en una lista hay códigos de item repetidos en la misma fase, la API rechaza ese código en lugar de elegir uno.

### Ejemplo para n8n

`docs/ejemplos/ejemplo_n8n.json` es un flujo completo para importar en n8n: crea la plantilla, la lista y la ejecución, rellena y completa sus tres fases (todos los tipos de respuesta, elementos, GPS y foto), consulta el resultado y descarga el PDF.

- En el nodo «Configuración» se indican `urlApi` (hasta `/api/`, con la barra final) y `claveApi`, además del inspector y la matrícula.
- Con n8n en Docker en el mismo equipo, la dirección es `http://host.docker.internal:8080/api/`.
- Cada ejecución del flujo crea una plantilla y una lista nuevas, con la fecha y la hora en el código.
- La clave queda guardada dentro del flujo: no se exporta ni se sube al repositorio con ella puesta.

### Fuera de I4

- Aprobar, rechazar y reabrir: los decide una persona en la aplicación.
- Borrar ejecuciones.

## I5 en detalle: documentación de la API

Objetivo: que quien vaya a conectar otra aplicación encuentre en un solo sitio qué puede pedir, con qué datos y qué recibe, sin leer el código ni estos documentos.

### Página «API»

Nueva entrada en el menú, `/api-docs`, **solo para administradores con sesión iniciada**. Describe en español las 15 rutas, en tres grupos:

| Grupo | Rutas |
|---|---|
| Plantillas y listas | crear, listar y ver una plantilla; crear, listar y ver una lista |
| Ejecuciones | `crearEjecucion`, `verEjecucion`, `buscarEjecuciones`, `guardarInspeccion`, `adjuntarFoto`, `completarInspeccion`, `verFoto` |
| Informes | `descargarPdf`, `descargarExcel` |

De cada una: para qué sirve, parámetros y campos con su tipo y sus límites, un ejemplo de petición y de respuesta, y sus errores. Al principio, cómo enviar la clave, el orden habitual de las llamadas y la descarga del flujo de ejemplo para n8n.

### Archivo OpenAPI

`/api-docs/openapi.json`, con botón de descarga. Es el formato estándar para importar la API en Postman, Insomnia o generadores de código. Lleva la dirección desde la que se descarga. n8n no importa este formato: para él está `docs/ejemplos/ejemplo_n8n.json`.

### Probar desde la página

- Las rutas de **consulta** se pueden probar escribiendo la clave. La clave no se guarda: se pierde al cerrar o recargar la página.
- Las que **crean o modifican** solo muestran sus ejemplos, sin botón para enviarlas, para no cambiar datos reales por error.

### Cómo se hace

- Un archivo OpenAPI escrito a mano en el proyecto y la interfaz Swagger UI, servida por la propia aplicación y sin conexión con servicios externos. Añade una dependencia: `org.webjars:swagger-ui`.
- Se descarta generarlo desde el código (`springdoc`): llenaría los controladores y DTO de anotaciones y no explica bien reglas como «lo que no se envía no cambia».
- Para que no se quede anticuado, los tests fallan si hay una ruta o un parámetro sin documentar, o documentado y ya inexistente, y envían los ejemplos a la aplicación para comprobar que funcionan.

### Errores siempre en JSON

Pendiente desde I1: una ruta de `/api` inexistente, un método no admitido (`405`) o un formato no disponible (`406`) responden con una página HTML. Pasan a responder en JSON, como los demás errores.

### README

La sección «API» dice que funciona «sin autenticación» y solo nombra cuatro rutas. Se corrige.

### Qué no cambia

- Las rutas, sus datos y la clave. Las demás pantallas. La base de datos.

### Comprobaciones previstas

- Acceso: administrador sí; inspector, consulta y sin sesión, no.
- La página en el navegador, en escritorio y móvil, con la imagen de producción y sin conexiones externas.
- Probar una consulta con clave correcta e incorrecta.
- Validar el archivo con una herramienta OpenAPI.

### Cómo quedó

- `ApiDocsController`: la página (`templates/api-docs.html`), el archivo OpenAPI y el ejemplo de n8n. Los dos archivos están en `src/main/resources/api`.
- `SecurityConfig`: `/api-docs` y los archivos de Swagger UI, solo para administradores.
- `ApiRequestExceptionResolver`: los errores 404, 405 y 406 de `/api`, en JSON. Las pantallas conservan sus páginas de error.
- `js/api-docs.js` traduce las etiquetas de Swagger UI, que solo existe en inglés. Una etiqueta nueva, al actualizar la dependencia, saldría en inglés.
- No se muestra la orden `curl` que genera Swagger UI, porque lleva la clave a la vista.

### Al cambiar la API

- Una ruta, un parámetro o un campo nuevo se añade a `src/main/resources/api/openapi.json`; si falta, fallan los tests.
- El ejemplo de n8n está en dos sitios, `docs/ejemplos` y `src/main/resources/api`, y tienen que ser iguales; si no, fallan los tests.
- Al cambiar la versión de `swagger-ui` en `pom.xml`, cambiarla también en `api-docs.html` y en `ApiDocsTest`.

### Fuera de I5

- Una clave por aplicación.
- Publicar la documentación fuera de la aplicación.

## Comprobaciones

I4, 17/12/2026, en la imagen Docker de producción limitada a 768 MB, con PostgreSQL 16:

- Ejecución completa por la API: crear, rellenar dos inspecciones de 34 items con GPS, foto y elementos, y completar. Guardar tarda menos de 0,1 s y adjuntar una foto de 1,1 MB, 0,1 s.
- La foto descargada es idéntica a la enviada, los datos se ven en la pantalla y el PDF básico los incluye.
- Si un dato no es válido no se guarda ninguno, y un intento fallido de completar no deja la fecha puesta.
- Cuatro peticiones de completar a la vez, 15 veces: siempre una aceptada y tres `409`.
- Treinta guardados a la vez sobre la misma inspección: se conservan los treinta.
- Fotos de más de 5 MB, hasta 20 MB: `400` explicado.
- El flujo de ejemplo, en n8n 3.6.6: los 16 nodos terminan bien, la ejecución queda completada con sus datos y se descarga el PDF.
- Un carácter nulo y una fecha fuera de rango daban `500`; corregidos a `400`.

I3, 16/12/2026, en la imagen Docker de producción limitada a 768 MB, con PostgreSQL 16 y 5.002 ejecuciones, la mayoría de 128 items:

- Búsqueda: entre 0,1 y 0,3 s con 20 por página y hasta 0,5 s con 100. Buscar una matrícula entre todas, 0,25 s.
- Recorrer las 51 páginas devuelve las 5.002 ejecuciones sin repetir ninguna.
- PDF básico en 0,9 s el primero. Excel de 200 ejecuciones (unos 25.500 items) en 0,8 s; se abre y tiene todas las filas.
- Tres búsquedas, un Excel y dos PDF a la vez: todo en 1 s, sin errores ni falta de memoria.
- Pidiendo un PDF, los errores `400` y `404` llegan en JSON y en español.
- El PDF avanzado se comprobó en los tests, no en esta imagen.

I2, 16/12/2026, en la imagen Docker de producción con PostgreSQL 16 y 153 listas, 150 de ellas con 100 items:

- Con solo los datos leídos de una lista creada desde plantilla (códigos, tipos y opciones), `crearEjecucion` inicia la ejecución y completa las cabeceras.
- La lista de `docs/ejemplos/lista.json`, leída, con otro código y enviada de nuevo, crea una copia con el mismo contenido.
- Recorrer las 8 páginas devuelve las 153 listas en orden, sin repetir ni saltar ninguna.
- Tiempos: 0,1 s con 20 listas y entre 0,5 y 0,8 s con 100.
- `400`, `401` y `404` en JSON y con el mensaje en español. Ningún error en el registro.

I1, 16/12/2026, en la imagen Docker de producción con PostgreSQL 16 y 152 plantillas:

- La plantilla de `docs/ejemplos/plantilla.json`, leída por la API, con otro código y enviada de nuevo, crea una copia con el mismo contenido.
- Recorrer las 8 páginas devuelve las 152 plantillas en orden, sin repetir ni saltar ninguna. Una página de 100 tarda 0,2 s.
- "CAMION" encuentra "Camión".
- `400`, `401` y `404` en JSON y con el mensaje en español.
- Ya pasaba antes y no se ha cambiado: un método no admitido (`DELETE`) o pedir HTML en vez de JSON se rechaza bien (405 y 406), pero con una página HTML en lugar de JSON.

I5, 17/12/2026, con la imagen de producción, PostgreSQL 16 desechable y el navegador:

- Las 15 rutas se ven en español, en escritorio y en móvil, sin desplazamiento horizontal. La página no conecta con ningún sitio externo.
- Con una clave incorrecta, la consulta de prueba responde 401; con la correcta, muestra los datos, la foto y la descarga del PDF. La clave no queda guardada en el navegador.
- Las rutas que crean o modifican no tienen botón para enviarlas.
- Los ejemplos de la documentación, enviados en orden, llevan una ejecución hasta completarla.
- `/api/nada`, `DELETE /api/templates`, `GET /api/crearEjecucion` y pedir HTML responden 404, 405, 405 y 406 en JSON.
- El archivo OpenAPI es válido según Redocly. No se ha importado en Postman.
