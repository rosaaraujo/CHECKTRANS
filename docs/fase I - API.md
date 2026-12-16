# Fase I: resto de la API

Permite que otras aplicaciones (un ERP, un programa de flotas, n8n, una app propia) consulten listas y ejecuciones y rellenen inspecciones sin entrar en las pantallas. Mismo ciclo de trabajo: cada punto se explica aquí con detalle cuando se pide y se implementa cuando se confirma.

## Seguimiento

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| I1 | Consultar y listar plantillas | Hecho | 16/12/2026 | 377 en verde | Probado en la imagen de producción |
| I2 | Consultar y listar listas | Hecho | 16/12/2026 | 384 en verde | Probado en la imagen de producción |
| I3 | Buscar ejecuciones y descargar sus informes | Pendiente | | | Informes incluidos el 16/12/2026 |
| I4 | Rellenar y completar inspecciones | Pendiente | | | |
| I5 | Documentación OpenAPI/Swagger | Pendiente | | | |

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

Página que describe cada ruta, sus campos, errores y ejemplos, y archivo OpenAPI para importarla en Postman, n8n y otras herramientas. Solo para administradores con sesión iniciada. Va al final para describir la API ya terminada.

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

## Comprobaciones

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
