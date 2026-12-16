# Fase I: resto de la API

Permite que otras aplicaciones (un ERP, un programa de flotas, n8n, una app propia) consulten listas y ejecuciones y rellenen inspecciones sin entrar en las pantallas. Mismo ciclo de trabajo: cada punto se explica aquí con detalle cuando se pide y se implementa cuando se confirma.

## Seguimiento

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| I1 | Consultar y listar plantillas | Hecho | 16/12/2026 | 377 en verde | Probado en la imagen de producción |
| I2 | Consultar y listar listas | Pendiente | | | |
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

## Comprobaciones

I1, 16/12/2026, en la imagen Docker de producción con PostgreSQL 16 y 152 plantillas:

- La plantilla de `docs/ejemplos/plantilla.json`, leída por la API, con otro código y enviada de nuevo, crea una copia con el mismo contenido.
- Recorrer las 8 páginas devuelve las 152 plantillas en orden, sin repetir ni saltar ninguna. Una página de 100 tarda 0,2 s.
- "CAMION" encuentra "Camión".
- `400`, `401` y `404` en JSON y con el mensaje en español.
- Ya pasaba antes y no se ha cambiado: un método no admitido (`DELETE`) o pedir HTML en vez de JSON se rechaza bien (405 y 406), pero con una página HTML en lugar de JSON.
