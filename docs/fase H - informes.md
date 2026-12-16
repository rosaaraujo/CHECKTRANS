# Fase H: informes y dashboard

Mismo ciclo de trabajo: cada punto se explica aquí con detalle cuando se pide y se implementa cuando se confirma.

## Seguimiento

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| H1 | Filtro por texto y fechas en el histórico de ejecuciones | Hecho | 16/12/2026 | 308 en verde | Probado también con PostgreSQL |
| H2 | PDF de una ejecución | Pendiente | | | |
| H3 | Excel (XLSX) de una ejecución | Pendiente | | | |
| H4 | Dashboard de indicadores con filtros | Pendiente | | | |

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

## Comprobaciones

H1, 16/12/2026, en una aplicación aparte con PostgreSQL 16 y 12 ejecuciones:

- Por matrícula ("1205 abc") sale una; por "camion", "MAÑANA" o "REVISION" salen las que corresponden, con o sin acentos. `%` no encuentra nada.
- Una ejecución de las 23:59 entra al filtrar por su día. Una fecha no válida en la dirección da error 400.
- La segunda página conserva los filtros.
- A 390 px no hay desplazamiento horizontal, los campos miden 44 px y los filtros quedan abiertos cuando hay alguno puesto.
