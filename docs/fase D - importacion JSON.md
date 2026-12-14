# Fase D: D1, crear plantillas y listas desde JSON

Crear plantillas y listas completas, con todas sus características, enviando un JSON a un endpoint POST. Lo usarán otras aplicaciones o funciones que generen esos JSON (por detallar). **Solo crea:** no modifica plantillas ni listas existentes y no hay formulario de subida.

**Todas las peticiones necesitan la clave de la API** en la cabecera `X-API-Key` (desde E4, `docs/fase E - autenticacion.md`). Sin ella responden `401`.

## Seguimiento

| Punto | Descripción | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| D1 | Crear plantillas y listas desde JSON (`POST /api/templates` y `POST /api/checklists`) | Hecho | 13/12/2026 | 179 en verde | Sin cambios de base de datos ni pantalla de subida |
| D2 | Crear y consultar ejecuciones (`POST /api/crearEjecucion` y `GET /api/verEjecucion`) | Hecho | 13/12/2026 | 186 en verde; probado en la app con PostgreSQL 16 | Sin cambios de base de datos |

## Endpoints

| Método y ruta | Crea |
|---|---|
| `POST /api/templates` | Plantilla con su versión 1 |
| `POST /api/checklists` | Lista con su versión 1, desde el contenido del JSON o copiando una plantilla |

`Content-Type: application/json`, un objeto por petición; todo o nada (una transacción).

## Estructura del JSON de plantilla

```json
{
  "code": "CAMION",
  "name": "Revisión de camión",
  "description": "Antes de salir",
  "headers": [
    { "code": "MAT", "label": "Matrícula", "headerType": "TEXT", "required": true },
    { "code": "KM", "label": "Kilómetros", "headerType": "NUMBER" },
    { "code": "FEC", "label": "Fecha de salida", "headerType": "DATE" },
    { "code": "TUR", "label": "Turno", "headerType": "SELECT", "options": "Mañana\nTarde\nNoche" }
  ],
  "phases": [
    {
      "code": "CAB",
      "name": "Cabina",
      "description": "Interior",
      "items": [
        { "code": "I1", "description": "Cinturones", "itemType": "YES_NO_NA", "required": true },
        { "code": "I2", "description": "Limpieza", "itemType": "SELECT", "options": "Bueno-Regular-Malo" },
        { "code": "I3", "description": "Anotaciones", "itemType": "TEXT" },
        { "code": "I4", "description": "Presión", "itemType": "NUMBER" },
        { "code": "I5", "description": "Próxima ITV", "itemType": "DATE" }
      ],
      "elements": [
        {
          "name": "Extintor",
          "characteristics": [
            { "name": "Número de serie", "type": "TEXT", "required": true },
            { "name": "Peso", "type": "NUMBER" },
            { "name": "Caducidad", "type": "DATE", "required": true },
            { "name": "Estado", "type": "SELECT", "options": "Bueno-Malo" }
          ]
        }
      ]
    }
  ]
}
```

| Campo | Obligatorio | Regla |
|---|---|---|
| `code` (plantilla o lista) | Sí | Hasta 20, único |
| `name` | Sí | Hasta 200 |
| `description` (plantilla, fase) | No | Hasta 4000 |
| `headers[].code` / `label` | Sí | Hasta 20, único / hasta 200 |
| `headers[].headerType` | Sí | `TEXT`, `NUMBER`, `DATE`, `SELECT` |
| `headers[].options` | En `SELECT` | Una opción por línea (`\n`) |
| `phases[].code` / `name` | Sí | Hasta 20, único / hasta 200 |
| `items[].code` | Sí | Hasta 20, único dentro de la fase |
| `items[].description` | Sí | Hasta 500 |
| `items[].itemType` | Sí | `YES_NO_NA`, `SELECT`, `TEXT`, `NUMBER`, `DATE`, `PHOTO`, `GPS` |
| `items[].options` | En `SELECT` | Dos o más, distintas, separadas por guion |
| `elements[].name` | Sí | Único en la fase; al menos una característica |
| `characteristics[].type` | Sí | `TEXT`, `NUMBER`, `DATE`, `SELECT` |
| `characteristics[].options` | En `SELECT` | Como en los items |
| `required` | No | `false` si se omite |

El orden de cabeceras, fases, items, elementos y características es el de los arrays. `headers`, `phases`, `items` y `elements` pueden omitirse.

### Color e icono (F4)

La plantilla o lista y cada fase admiten `color` e `icon`, opcionales. Un valor fuera de la paleta se rechaza (400, en `errors.color` o `errors['phases[0].icon']`).

- `color`: `blue`, `green`, `red`, `orange`, `yellow`, `purple`, `teal`, `grey`.
- `icon`: `truck`, `truck-moving`, `trailer`, `van-shuttle`, `bus`, `car`, `motorcycle`, `train`, `plane`, `ship`, `gas-pump`, `oil-can`, `car-battery`, `lightbulb`, `wrench`, `screwdriver-wrench`, `fire-extinguisher`, `shield-halved`, `snowflake`, `box`, `clipboard-check`, `triangle-exclamation`.

`GET /api/verEjecucion` los devuelve en `checklist` y en cada inspección cuando existen. Con `templateCode` se heredan los de la plantilla y no se pueden enviar.

## JSON de lista

Lista con contenido propio: el mismo objeto (sin `description` en la raíz).

Lista copiada de una plantilla (sin `headers` ni `phases`; `name` opcional):

```json
{ "code": "LST-001", "name": "Camión 12", "templateCode": "CAMION" }
```

Enviar `templateCode` junto con `headers` o `phases` se rechaza.

Ejemplos en `docs/ejemplos/`: `plantilla.json`, `lista.json` y `lista-desde-plantilla.json` (necesita la plantilla `CAMION`).

```powershell
curl.exe -i -X POST http://localhost:8080/api/templates -H "X-API-Key: $env:CHECKTRANS_API_KEY" -H "Content-Type: application/json" --data-binary "@docs/ejemplos/plantilla.json"
```

El JSON se envía en UTF-8.

## Respuestas

| Código | Cuándo | Cuerpo |
|---|---|---|
| `201` | Creada (cabecera `Location`) | `{ "id": 1, "code": "CAMION", "url": "/templates/1" }` |
| `401` | Falta la clave de la API o no es válida | `{ "message": "...", "errors": {} }` |
| `400` | Datos no válidos, campo desconocido o JSON ilegible | `{ "message": "...", "errors": { "phases[0].items[1].options": "..." } }` |
| `404` | No hay plantilla activa con ese `templateCode` | `{ "message": "...", "errors": {} }` |
| `409` | Código repetido | igual |
| `415` | El contenido no es `application/json` | igual |

## Implementación

- `controller/ImportController`, `dto/ChecklistImportDTO`, `ImportResultDTO` y `ApiErrorDTO`.
- `ChecklistService.createFromImport`; las plantillas usan `ChecklistTemplateService.create`.
- `exception/ApiExceptionHandler`, solo para `ImportController`.
- `ContentRules` comprueba además los tipos de cabecera e item y que una cabecera `SELECT` tenga opciones; vale también para el editor.
- `spring.jackson.deserialization.fail-on-unknown-properties: true`.

## Comprobaciones en la aplicación

13/12/2026, con PostgreSQL 16 en una base desechable (migraciones `V1` a `V6`).

| Comprobación | Resultado |
|---|---|
| Enviar los tres ejemplos | `201` en cada uno |
| Repetir la plantilla; `templateCode` inexistente; campo mal escrito | `409`, `404` y `400` con el campo |
| Abrir la plantilla importada en el editor y guardar | "No había cambios que guardar" |
| Ejecutar la lista importada | La ejecución se abre |

## D2 - Crear y consultar ejecuciones

Implementado el 13/12/2026. Otras aplicaciones podrán iniciar una ejecución de una lista y consultar su contenido.

### `POST /api/crearEjecucion`

```json
{
  "checklistId": 2,
  "inspector": "Ana López",
  "headers": { "MAT": "1234ABC", "KM": "1500", "FEC": "2026-12-14", "TUR": "Mañana" }
}
```

- Usa la versión actual de la lista.
- `checklistId` e `inspector` (hasta 100) son obligatorios. `headers` va por **código** de cabecera; "s/a" se entiende como "según aplique".
- Se guardan cabeceras e inspector y la inspección I-00 queda **completada** con la fecha y hora actuales.
- Si la lista no tiene cabeceras, no se admite `headers` y el inspector se asigna a I-01, que queda pendiente.
- **Siempre crea una ejecución nueva**, aunque haya otra en curso de la misma lista.
- `400` sin crear nada: falta una cabecera obligatoria, código desconocido, número o fecha (`aaaa-mm-dd`) no válidos, opción que no existe, lista sin contenido. `404`: la lista no existe.
- `201` con `Location` y el mismo JSON que `verEjecucion`.

### `GET /api/verFoto?id=5` (F5)

Devuelve la imagen JPEG de una foto, con la clave de la API. En `verEjecucion`, el `value` de un item `PHOTO` es esta dirección.

En `verEjecucion`, el `value` de un item `GPS` (F6) es `latitud,longitud,precisión` (grados y metros).

### `GET /api/verEjecucion?id=7`

```json
{
  "id": 7,
  "status": "IN_PROGRESS",
  "startDateTime": "2026-12-14T08:00:00",
  "endDateTime": null,
  "checklist": { "id": 2, "code": "LST-001", "name": "Camión 12", "version": 1 },
  "url": "/executions/7",
  "inspections": [
    {
      "code": "I-00", "name": "Datos de cabecera", "status": "COMPLETED",
      "inspector": "Ana López", "date": "2026-12-14T08:00:00", "observations": null,
      "headers": [ { "code": "MAT", "label": "Matrícula", "type": "TEXT", "required": true, "value": "1234ABC" } ],
      "items": [], "elements": []
    },
    {
      "code": "I-01", "name": "Cabina", "status": "CURRENT",
      "inspector": null, "date": null, "observations": null,
      "headers": [],
      "items": [ { "code": "I1", "description": "Cinturones", "type": "YES_NO_NA", "required": true, "value": null, "observations": null } ],
      "elements": [
        { "name": "Extintor", "quantity": 1, "units": [ { "Peso": "6", "Estado": "Bueno" } ] }
      ]
    }
  ]
}
```

`status` de inspección: `COMPLETED`, `CURRENT` o `PENDING`. `404` si la ejecución no existe.

### Efecto en la aplicación actual
Al poder haber varias ejecuciones en curso de una lista:
- `reopen` deja de rechazar la reapertura cuando hay otra en curso (`ChecklistExecutionService`).
- El botón "Ejecutar" sigue abriendo la más reciente en curso; las demás se abren desde la lista de ejecuciones. No hay restricción en la base de datos, así que no hace falta script Flyway.

### Implementación
- `controller/ExecutionApiController` (`/api`), con los dos endpoints.
- `dto/ExecutionCreateDTO` y `dto/ExecutionViewDTO` (registros), para que el JSON no dependa de los DTO de las pantallas.
- `ChecklistExecutionService.createWithHeaders`: en una transacción, reutiliza `addInspections`, `normalizeHeaderValue` y `requireFilled`; `startExecution` no cambia.
- `normalizeHeaderValue` comprueba además que el valor de una cabecera `SELECT` sea una de sus opciones.
- `exception/ApiExceptionHandler`: añadir el nuevo controlador, `InspectionRejectedException` (400) y parámetro ausente o no numérico (400).

### Verificación (al implementar)
Tests AAA (201, 400, 404, dos ejecuciones de la misma lista, reapertura), `.\mvnw.cmd test` y prueba en la aplicación: crear desde la API, ver la ejecución en pantalla, seguirla y comprobar `verEjecucion`.

Sin autenticación, como D1: solo en local.

### Comprobaciones en la aplicación (D2)

| Comprobación | Resultado |
|---|---|
| `crearEjecucion` con la lista de ejemplo | `201`, I-00 completada |
| Sin una cabecera obligatoria; `verEjecucion` de un id inexistente | `400` y `404` |
| Segunda ejecución de la misma lista | Se crea; las dos aparecen en Ejecuciones |
| Reabrir la primera con otra en curso | "Inspección reabierta" |
