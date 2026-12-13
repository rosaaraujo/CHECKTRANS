# Fase D: D1, crear plantillas y listas desde JSON

Crear plantillas y listas completas, con todas sus características, enviando un JSON a un endpoint POST. Lo usarán otras aplicaciones o funciones que generen esos JSON (por detallar). **Solo crea:** no modifica plantillas ni listas existentes y no hay formulario de subida.

**Los endpoints no piden usuario ni contraseña** (no hay login hasta la Fase 13): usar solo en local.

## Seguimiento

| Punto | Descripción | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| D1 | Crear plantillas y listas desde JSON (`POST /api/templates` y `POST /api/checklists`) | Hecho | 13/12/2026 | 179 en verde | Sin cambios de base de datos ni pantalla de subida |
| D2 | Por planificar | Pendiente | | | |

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
| `items[].itemType` | Sí | `YES_NO_NA`, `SELECT`, `TEXT`, `NUMBER`, `DATE` |
| `items[].options` | En `SELECT` | Dos o más, distintas, separadas por guion |
| `elements[].name` | Sí | Único en la fase; al menos una característica |
| `characteristics[].type` | Sí | `TEXT`, `NUMBER`, `DATE`, `SELECT` |
| `characteristics[].options` | En `SELECT` | Como en los items |
| `required` | No | `false` si se omite |

El orden de cabeceras, fases, items, elementos y características es el de los arrays. `headers`, `phases`, `items` y `elements` pueden omitirse.

## JSON de lista

Lista con contenido propio: el mismo objeto (sin `description` en la raíz).

Lista copiada de una plantilla (sin `headers` ni `phases`; `name` opcional):

```json
{ "code": "LST-001", "name": "Camión 12", "templateCode": "CAMION" }
```

Enviar `templateCode` junto con `headers` o `phases` se rechaza.

Ejemplos en `docs/ejemplos/`: `plantilla.json`, `lista.json` y `lista-desde-plantilla.json` (necesita la plantilla `CAMION`).

```powershell
curl.exe -i -X POST http://localhost:8080/api/templates -H "Content-Type: application/json" --data-binary "@docs/ejemplos/plantilla.json"
```

El JSON se envía en UTF-8.

## Respuestas

| Código | Cuándo | Cuerpo |
|---|---|---|
| `201` | Creada (cabecera `Location`) | `{ "id": 1, "code": "CAMION", "url": "/templates/1" }` |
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
