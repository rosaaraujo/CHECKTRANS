# CHECKTRANS - Fase C: Cambios conceptuales y de diseño

Fase abierta el 13/12/2026, antes de retomar las fases pendientes (resto de la 8 y 10 a 13). Revisa elementos, funciones, dependencias y visualización de lo hecho hasta ahora.

Ideas centrales: plantillas y listas se editan enteras en una sola página; la lista es una definición propia y versionada; la ejecución de una lista y versión se realiza por inspecciones secuenciales.

## Ciclo de trabajo

Cada punto se hace solo cuando se pide por su número, y de uno en uno:

1. Explicar el punto con detalle, añadir la explicación a su apartado y esperar confirmación.
2. Implementar.
3. Test nuevo o ajustado (patrón AAA).
4. `.\mvnw.cmd test`.
5. Anotar aquí estado, fecha, tests, notas y la comprobación en la aplicación (y en los `.md` afectados).
6. Enseñar el resultado. Commit solo si se pide.

**Estándares:** Controller → Service → Repository, DTOs, sin Lombok ni comentarios, inyección por constructor, Thymeleaf + Vanilla JS. Un cambio en una entidad lleva su script Flyway.

## Seguimiento

Estados: Pendiente, En curso, Hecho, Descartado.

| Punto | Título | Estado | Fecha | Tests | Notas |
|-------|--------|--------|-------|-------|-------|
| C01 | Plantilla completa en una sola página | Hecho | 13/12/2026 | 157 en verde (antes 223: se retiran los de las pantallas eliminadas); probado en la app con PostgreSQL 16 | Script `V2`. Los items de lista de opciones se comportan como SI-NO-NA en listas y ejecuciones hasta C02 y C03 |
| C02 | Estructura de la lista: versiones y fases | Hecho | 13/12/2026 | 164 en verde; probado en la app con PostgreSQL 16 | Script `V3`, que borra listas y ejecuciones. Los elementos adicionales siguen hasta C05 |
| C03 | Ejecución por inspecciones | Hecho | 13/12/2026 | 150 en verde (se retiran los de estados y cabeceras de la lista); probado en la app con PostgreSQL 16 | Script `V4`, que borra las ejecuciones |
| C04 | Visualización de listas y ejecuciones | Hecho | 13/12/2026 | 156 en verde; probado en la app con PostgreSQL 16 | Sin cambios de base de datos |
| C05 | Edición de la lista | Hecho | 13/12/2026 | 165 en verde; probado en la app con PostgreSQL 16 | Script `V5`, que quita las observaciones de los items de lista |
| C06 | Items de tipo texto, fecha y número | Hecho | 13/12/2026 | 166 en verde; probado en la app con PostgreSQL 16 | Sin cambios de base de datos |
| C07 | Elementos en las fases | Hecho | 13/12/2026 | 169 en verde; probado en la app con PostgreSQL 16 | Script `V6`, que solo añade columnas |

## Modelo acordado

| Elemento | Contiene |
|---|---|
| Plantilla | Código, nombre, descripción, versiones |
| Versión de plantilla | Cabeceras, fases e items |
| Lista | Código, nombre, plantilla de origen, versiones |
| Versión de lista | Cabeceras, fases e items |
| Ejecución | Lista y versión, inspecciones, estado |
| Inspección | Código (I-00, I-01...), inspector, fecha, observaciones, datos rellenados, estado |

### Reglas

- Un solo Guardar por edición crea **una** versión nueva; sin cambios, ninguna.
- Solo se ejecuta la **última** versión de una lista; una ejecución empezada termina con la suya.
- I-00 rellena las cabeceras; I-01 la primera fase, I-02 la segunda, etc. Sin cabeceras no hay I-00: se crean solo las inspecciones de las fases (I-01...).
- Las inspecciones son secuenciales y pueden hacerlas personas distintas, que escriben su nombre (no hay inicio de sesión hasta la Fase 13).
- La inspección actual se deduce de las completadas.
- Solo se puede reabrir la **última** completada, mientras no se haya completado la siguiente.
- Se aprueba o rechaza la ejecución entera, una vez completada la última inspección.
- Los elementos obligatorios se pueden eliminar de una lista, con confirmación.
- Las listas en blanco usan el mismo editor que las creadas desde plantilla.
- Lo añadido en una lista no vuelve a la plantilla.
- Las listas y ejecuciones actuales son de prueba y se pueden borrar. **Las plantillas se conservan.**

### Tipos de item

- **SI-NO-NA**, como hasta ahora.
- **Lista de opciones** (nuevo): opciones cerradas separadas por guiones (`Bueno-Regular-Malo`), que define quien crea la plantilla o edita la lista. Al inspeccionar solo se puede elegir una de ellas.
  - Se usa el tipo `SELECT` y el campo `options`, que ya existen en `ItemType` y en la plantilla pero hoy no se ofrecen en pantalla.
  - Al menos dos opciones, sin vacías ni repetidas. El guion separa, así que una opción no puede contenerlo.
  - C01 lo define en el editor; C02 y C05 copian y editan las opciones; C03 muestra el desplegable, valida la respuesta y amplía `checklist_execution_items.response_value` (hoy `varchar(10)`).

## Puntos

### C01 - Plantilla completa en una sola página

#### Qué pasa hoy

- Crear una plantilla solo pide código, nombre y descripción. Cabeceras, fases e items se dan de alta después, en seis pantallas distintas con su menú lateral.
- Solo crea versión nueva cambiar los datos de la plantilla. Añadir, modificar o borrar fases e items cambia la versión activa sin dejar rastro.
- Las cabeceras cuelgan de la plantilla, no de la versión.
- Los items tienen un campo `options` que ningún servicio guarda desde pantalla.

#### Qué se verá

| Dirección | Contenido |
|---|---|
| `/templates/new` | Editor vacío |
| `/templates/{id}/edit` | Editor con la versión activa |
| `/templates/{id}` | La versión activa completa, en solo lectura |
| `/templates/{id}/versions/{versionId}` | Una versión anterior completa, en solo lectura |

La página ocupa todo el ancho, sin columna derecha. De arriba abajo:

1. Botones: Guardar, Cancelar, Versiones, Crear lista y Desactivar.
2. Datos: código, nombre y descripción.
3. Cabeceras, una fila cada una: código, etiqueta, tipo, opciones (solo tipo selección), obligatorio.
4. Fases, plegables: código, nombre, descripción y sus items.
5. Items, una fila cada uno: código, descripción, tipo (SI-NO-NA o Lista de opciones), opciones, obligatorio.

Cada bloque tiene "Añadir"; cada fila, subir, bajar y eliminar. El orden es la posición en pantalla, así que desaparece el campo "Orden". Eliminar una fase con items pide confirmación. Nada se graba hasta pulsar Guardar; salir con cambios sin guardar avisa.

#### Guardado

- El formulario envía la plantilla entera; Controller → Service la valida y la graba en una sola transacción.
- Cualquier cambio, también solo de nombre o descripción, crea una versión nueva y la deja activa. Sin cambios no se crea. Las versiones anteriores no se modifican.
- El alta crea la plantilla con su versión 1 completa. Se admite sin cabeceras o sin fases.
- Si hay errores no se graba nada: se vuelve al editor con lo escrito, cada error junto a su campo y la fase desplegada.
- Códigos únicos: plantilla en toda la aplicación; cabeceras y fases dentro de la versión; items dentro de su fase.
- Las opciones de una lista se validan según "Tipos de item".
- Si otra persona guardó la plantilla mientras se editaba, se rechaza el guardado y se avisa, para no pisar sus cambios.

#### Base de datos (`V2`)

- `checklist_template_headers` pasa de `template_id` a `version_id`.
- Cada cabecera actual se copia a todas las versiones de su plantilla.
- Código único por versión.

#### Código

- Nuevo: un DTO con la estructura completa, el guardado en `ChecklistTemplateService`, la vista del editor, un fragmento de solo lectura y `static/js/template-editor.js`.
- `copyPhases` se sustituye por la creación de la versión a partir del formulario.
- `ChecklistService.create` pasa a leer las cabeceras de la versión activa.
- Se eliminan los controladores y servicios de cabecera, fase e item, sus DTO de alta, las vistas `header/`, `phase/` e `item/`, y `fragments/template-actions.html` (también se usa en `checklist/form.html`).
- Las direcciones antiguas de cabeceras, fases e items dejan de existir.

#### Tests

Se retiran los de los controladores y servicios eliminados; sus casos (código duplicado, orden, versión no activa) pasan a los de plantilla. Nuevos, entre otros: alta completa en un guardado, versión nueva solo si hay cambios, versiones anteriores intactas, errores sin grabar nada, opciones de lista no válidas y la migración de cabeceras de `V2`.

#### Notas de la implementación

- Los DTO de cabecera, fase e item (`...CreateDTO`) se reutilizan como filas del formulario; se eliminan los DTO de lectura.
- Errores nuevos: `TemplateContentException` (errores por campo) y `ConcurrentTemplateChangeException`. Se elimina `InactiveVersionException`.
- Si hay errores de formato (campos obligatorios o longitudes), los de códigos repetidos y opciones se muestran en el siguiente intento.
- La comprobación de "otra persona ha guardado" no cubre dos guardados en el mismo instante.

#### Ajustes de diseño (13/12/2026)

Pedidos tras probar el editor; sustituyen a lo descrito arriba en "Qué se verá":

- "Datos de la Plantilla", "Cabeceras" y "Fases" son secciones con el mismo encabezado azul, que se pliegan y despliegan. La consulta de la plantilla y de sus versiones usa el mismo encabezado en "Cabeceras" y "Fases".
- Código, nombre y descripción van en una sola línea.
- Guardar y Cancelar están al final del formulario; arriba quedan Versiones, Crear lista y Desactivar.

#### Límite hasta C02 y C03

Se podrán definir items de lista de opciones, pero las listas y ejecuciones seguirán tratándolos como SI-NO-NA hasta esos puntos.

### C02 - Estructura de la lista: versiones y fases

#### Qué pasa hoy

- La lista no tiene fases propias: cada item guarda el nombre y el orden de su fase. Una fase sin items se pierde.
- No se copian las opciones de los items de lista de opciones.
- La descripción de un item admite 500 caracteres en la plantilla y 255 en la lista, así que una plantilla válida puede hacer fallar la creación. Se confirmará con un test antes de corregirlo.
- La lista no tiene nombre ni versiones.

#### Qué cambia

- La lista pasa a tener nombre (obligatorio; se propone el de la plantilla) y versiones.
- Al crearla se genera la versión 1, copia completa de la versión activa de la plantilla: cabeceras, todas las fases (también las vacías) e items con su tipo, opciones y obligatorio. Cambiar después la plantilla no la afecta.
- Se anota de qué versión de plantilla salió.
- El detalle muestra las fases, incluidas las vacías, y el tipo y las opciones de cada item.

Modificar la lista (y crear la versión 2) es C05.

#### Se queda como está hasta C03

- Inspector, fecha, observaciones y estados siguen en la lista.
- Los valores de cabecera se siguen rellenando en el detalle, sobre la versión 1.
- La ejecución solo cambia lo necesario para leer las fases e items de la última versión.

#### Base de datos (`V3`)

- Tablas nuevas: versiones de lista y fases de lista.
- Los items cuelgan de la fase (con `options` y descripción de 500) y los valores de cabecera, de la versión.
- `checklists` gana el nombre y el número de versión de plantilla.
- **Borra las listas y ejecuciones existentes** (acordado: son de prueba). Las plantillas no se tocan.

#### Código

- Entidades `ChecklistVersion` y `ChecklistListPhase`.
- Cambios en `ChecklistService`, `ChecklistExecutionService`, sus DTO, `ChecklistController` y las vistas `checklist/`.

#### Tests

Copia completa con fase vacía y opciones, descripción de 500 caracteres, independencia respecto a la plantilla, ejecución a partir de las fases de la versión y migración `V3`.

#### Decidido: elementos adicionales y listas en blanco (13/12/2026)

Los "elementos adicionales" del alta se mantienen hasta C05, guardados en una fase "Elementos adicionales" (código `ADIC`), la última de la lista.

#### Notas de la implementación

- Confirmado con un test antes de corregirlo: una descripción de más de 255 caracteres hacía fallar la creación de la lista.
- El nombre solo se puede dejar vacío si se parte de una plantilla.
- El orden de los items es ahora por fase, no global.
- La ejecución incluye también las fases sin items.
- Se eliminan `ChecklistItemRepository` y `ChecklistHeaderValueRepository`, que no se usaban.

### C03 - Ejecución por inspecciones

#### Qué pasa hoy

- La lista lleva inspector, fecha, observaciones, estado y valores de cabecera: solo se puede "rellenar" una vez.
- La ejecución es un único formulario con todas las fases, que cualquiera edita entero hasta completarlo.
- Todos los items se responden SI-NO-NA, también los de lista de opciones.

#### Qué se verá

- El alta de una lista pide solo código, nombre y plantilla (y los elementos adicionales). La lista deja de tener estado.
- "Ejecutar" crea la ejecución sobre la última versión de la lista, con sus inspecciones: I-00 para las cabeceras (solo si hay) e I-01, I-02... una por fase. Si ya hay una en curso, se abre esa.
- La pantalla muestra todas las inspecciones con su estado. Solo se edita la actual; las completadas se consultan y las siguientes esperan.
- En cada inspección: nombre del inspector, fecha, observaciones y sus campos, con "Guardar" y "Completar inspección".
- Los items de lista de opciones se responden con un desplegable.
- "Reabrir" en la última completada.
- Al completar la última, la ejecución queda completada y se puede aprobar o rechazar.

#### Reglas al completar

- Exige inspector, fecha y los campos obligatorios de esa inspección.
- No se puede completar una inspección si la anterior no lo está.
- Una fase sin items tiene igualmente su inspección.
- Una ejecución aprobada o rechazada no se puede reabrir.

#### Base de datos (`V4`)

- La ejecución guarda la versión de lista y los estados en curso, completada, aprobada y rechazada.
- Las inspecciones amplían `checklist_execution_phases` (código, inspector, fecha, estado); los valores de cabecera cuelgan de I-00.
- Los items de ejecución guardan tipo y opciones; la respuesta deja de estar limitada a 10 caracteres.
- `checklists` pierde inspector, fecha, observaciones y estado; los valores de cabecera de la lista quedan solo como definición.
- **Borra las ejecuciones existentes.** Las listas y plantillas se conservan.

#### Código

`ChecklistExecution`, `ChecklistExecutionPhase`, sus servicios, controladores y DTO; `execution/execute.html` y `detail.html`; y se quita lo que sobra de las pantallas y el servicio de listas.

#### Tests

Generación de inspecciones con y sin cabeceras, orden obligatorio, obligatorios, respuesta fuera de las opciones, reapertura, aprobación, ejecución fijada a su versión y migración `V4`.

#### Decidido (13/12/2026)

La fecha de la inspección se rellena con la actual y se puede cambiar; desaparecen las observaciones generales de la ejecución; el listado de listas busca por código o nombre.

#### Notas de la implementación

- Las entidades conservan su nombre: una inspección es un `ChecklistExecutionPhase`; sus cabeceras, `ChecklistExecutionHeader`.
- Pantalla única `execution/detail.html` para todos los estados (se elimina `execute.html`); el resumen se calcula en `static/js/execution.js` y cuenta aparte las respuestas de lista.
- No se puede iniciar la ejecución de una lista sin cabeceras ni fases, ni reabrir una si ya hay otra en curso de la misma lista.
- Se elimina `ChecklistStatus`: los estados son los de la ejecución (`ExecutionStatus`).
- La búsqueda por inspector queda pendiente de C04.

### C04 - Visualización de listas y ejecuciones

#### Qué pasa hoy

- La tarjeta de una lista y su detalle no dicen si se ha ejecutado, cuándo ni en qué estado está.
- El listado de ejecuciones es una tabla con la inspección actual, inicio, fin y estado: no se ve cuánto falta ni quién ha inspeccionado, y no se puede filtrar.

#### Qué se verá

- **Tarjeta de lista:** la última ejecución (estado, fecha y avance, por ejemplo "2 de 4 inspecciones") o "Sin ejecutar".
- **Detalle de lista:** sus ejecuciones, de la más reciente a la más antigua, con versión, estado, avance y enlace.
- **Listado de ejecuciones:** avance, inspección actual, inspectores que han participado, búsqueda por inspector y filtro por estado.
- **Detalle de ejecución:** un resumen de las inspecciones arriba (código, nombre, quién, cuándo y estado) que lleva a cada una.

La búsqueda por inspector encuentra las ejecuciones en las que esa persona figura en alguna inspección.

#### Base de datos

Sin cambios ni script: todo sale de los datos que ya se guardan.

#### Código

Consultas nuevas en `ChecklistExecutionRepository`; datos de avance e inspectores en los DTO; `ChecklistService`, `ChecklistExecutionService`, sus controladores y las vistas `checklist/` y `execution/`.

#### Tests

Última ejecución y avance en la lista, búsqueda por inspector y filtro por estado (combinados y con paginación), y contenido de las vistas.

#### Decidido (13/12/2026)

La tarjeta muestra el estado de la última ejecución; el listado de ejecuciones sigue siendo una tabla; el detalle tiene un resumen de inspecciones.

#### Notas de la implementación

- La última ejecución es la iniciada más recientemente.
- El avance y los inspectores se calculan en `ChecklistExecutionDTO`.
- La etiqueta de estado es un fragmento común, `fragments/execution-status.html`.

### C05 - Edición de la lista

#### Qué pasa hoy

- Una lista no se puede modificar: solo crear, ejecutar y borrar.
- Una lista sin plantilla solo admite "elementos adicionales" sueltos, sin cabeceras ni fases.

#### Qué se verá

- "Editar" en el detalle de la lista abre el editor de las plantillas, con las mismas secciones plegables: código y nombre, cabeceras y fases con sus items, heredados o nuevos.
- Cada Guardar con cambios crea una versión nueva; sin cambios, ninguna. Ni la plantilla ni las ejecuciones ya empezadas cambian.
- Quitar un elemento obligatorio pide confirmación.
- "Versiones" muestra el historial, con las anteriores en solo lectura.
- Una lista nueva sin plantilla abre directamente el editor y desaparecen los "elementos adicionales" del alta.

#### Guardado

Las mismas reglas que en la plantilla: códigos únicos (cabeceras y fases en la versión, items en su fase), opciones válidas, errores junto a cada campo y rechazo si otra persona ha guardado mientras tanto.

#### Base de datos (`V5`)

- Los items sin código (los antiguos elementos adicionales) reciben uno automático, porque el editor lo exige.
- Se quita el campo "observaciones" de los items de lista, que solo se podía escribir en los elementos adicionales. **Se pierde lo escrito en él.**

No se borran listas, ejecuciones ni plantillas.

#### Código

Fragmento `template-editor.html` y `template-editor.js` comunes a plantillas y listas; `ChecklistService` (guardar versión y consultar el historial), `ChecklistController` y vistas `checklist/`.

#### Tests

Guardado que crea una versión, sin cambios, edición simultánea, validaciones, independencia de la plantilla y de las ejecuciones empezadas, lista en blanco, historial y migración `V5`.

#### Decidido (13/12/2026)

"Ejecutar" sigue abriendo la ejecución en curso, aunque sea de una versión anterior, y el detalle de la lista lo avisa. Cambiar solo el código o el nombre crea versión.

#### Notas de la implementación

- Una lista en blanco se crea sin versiones; el primer guardado crea la versión 1.
- El código y el nombre son de la lista, no de cada versión: al cambiarlos se ven también en las versiones anteriores y en sus ejecuciones. El contenido no cambia.
- La confirmación al quitar un obligatorio se pide al eliminar un item o una cabecera; al eliminar una fase con items se sigue pidiendo la de la fase.
- Las reglas de validación, comunes a plantillas y listas, están en `ContentRules`.
- Corregido un fallo de C01: un item desmarcado como obligatorio se guardaba como obligatorio, en plantillas y listas. Los items de plantilla que se intentaron marcar como opcionales siguen como obligatorios y hay que desmarcarlos de nuevo.

### C06 - Items de tipo texto, fecha y número

#### Qué se verá

- El tipo de un item, en plantillas y listas, puede ser además Texto, Número o Fecha.
- En la inspección cada uno se rellena con su campo (texto, número o calendario).
- El resumen de la ejecución cuenta SI, NO y NA solo en los items de ese tipo; el resto de respuestas van en "Otras".

#### Base de datos

Sin cambios.

#### Tests

Edición con los tipos nuevos, respuesta válida y no válida al inspeccionar y vista.

#### Notas de la implementación

- Los números admiten decimales y las fechas se muestran como dd/MM/aaaa.
- El tipo `TIME` y los demás de `ItemType` siguen sin ofrecerse.

### C07 - Elementos en las fases

#### Qué se verá

- Cada fase puede tener, además de items, **elementos** (por ejemplo, "Extintor"), con una o varias **características** de tipo texto, número, fecha u opción (opciones separadas por guiones).
- Se definen en el editor de plantillas y de listas, y se copian al crear la lista.
- En la inspección se indica **cuántos** hay de cada elemento y se rellenan las características de cada uno.

#### Supuestos (corregir si no es así)

- Cada característica puede marcarse obligatoria.
- Para completar la inspección hay que indicar la cantidad de cada elemento; puede ser 0 y como máximo 100.
- Al reducir la cantidad se descartan los últimos, con confirmación si tenían datos.
- Los nombres no se repiten: elementos en su fase y características en su elemento. No llevan código.

#### Base de datos (`V6`)

Una columna `elements` en las fases de plantilla, de lista y de inspección, con la definición (y en la inspección las respuestas) en JSON. No borra nada.

#### Tests

Editor, validaciones, copia a lista y ejecución, cantidad y características al inspeccionar, completar, vistas y migración.

#### Notas de la implementación

- La definición y las respuestas son registros (`ElementDefinition`, `ElementResult`) guardados con un `AttributeConverter`; no hay tablas nuevas porque no se consulta por su contenido.
- La inspección genera los campos de cada unidad al indicar la cantidad, sin guardar antes.
- El resumen SI/NO/NA de la ejecución no cuenta las características.

## Supuestos

A revisar al explicar cada punto:

- Una fase sin items tiene igualmente su inspección.
- La última inspección se puede reabrir mientras la ejecución no esté aprobada ni rechazada.
- Los códigos I-nn son automáticos según el orden de las fases.
- Las cabeceras de tipo selección siguen como ahora (una opción por línea); el guion es solo para los items.
- El resumen de una ejecución sigue contando SI, NO, NA y pendientes; las respuestas de lista se cuentan aparte como respondidas.

## Por concretar

Otros cambios de visualización y dependencias.

## Comprobaciones en la aplicación

Recorrido final: crear una plantilla en una página, crear una lista, ejecutar la versión 1 con inspectores distintos, editar la lista (versión 2), ejecutarla y ver que la ejecución de la versión 1 y la plantilla no cambian.

| Punto | Comprobación | Resultado |
|-------|--------------|-----------|
| C01 | Arrancar sobre el esquema `V1` con una plantilla de dos versiones y una cabecera | `V2` aplicada; la cabecera queda en las dos versiones |
| C01 | Añadir dos fases y dos items, reordenar y guardar con una lista de una sola opción | No se graba; el error sale junto a "Opciones" |
| C01 | Corregir y guardar; volver a guardar sin cambios | Versión 3; después "No había cambios que guardar" |
| C01 | Consultar la versión 2 | Sin fases, como estaba |
| C01 | Alta completa en `/templates/new`, plegar una fase y cancelar su borrado | Plantilla creada con cabecera, fase e item en la versión 1 |
| C01 | Crear una lista desde la plantilla nueva | La lista lleva la cabecera de la versión activa |
| C01 | Plegar "Datos" y "Cabeceras" y guardar con el botón del final | Las secciones se pliegan y la plantilla se graba |
| C02 | Arrancar con `V3` sobre una base en la versión anterior con una lista | Migración aplicada; la lista anterior se borra y las plantillas se conservan |
| C02 | Crear una lista desde una plantilla con descripción de 400 caracteres, lista de opciones, fase vacía y un elemento adicional | Versión 1 con las tres fases, las opciones y el nombre de la plantilla |
| C02 | Ejecutar la lista | La ejecución tiene las tres fases |
| C03 | Arrancar con `V4` sobre una base en la versión anterior con una lista y una ejecución | La lista se conserva y la ejecución se borra |
| C03 | Ejecutar una lista con cabecera y dos fases | I-00, I-01 e I-02; solo la actual es editable |
| C03 | Completar sin inspector ni el campo obligatorio | No se completa y se indica lo que falta |
| C03 | Completar las tres con distinto inspector, con un item de lista de opciones | Ejecución completada; respuesta elegida en el desplegable |
| C03 | Reabrir, volver a completar y aprobar | Se conserva la respuesta; aprobada ya no se puede reabrir |
| C04 | Listas con una ejecución a medias y sin ejecutar | La tarjeta muestra estado, fecha y avance, o "Sin ejecutar" |
| C04 | Filtrar ejecuciones por parte del nombre y por estado | Aparece la que coincide; si no hay ninguna, se indica |
| C04 | Abrir el detalle de la lista y de la ejecución | Tabla de ejecuciones y resumen de inspecciones |
| C05 | Arrancar con `V5` sobre una base en la versión anterior con un elemento adicional | Recibe el código `AD-1`; la lista se conserva |
| C05 | Editar la lista, ejecutarla y volver a editarla quitando un obligatorio | Pide confirmación; versiones 2 y 3 y aviso de ejecución en curso antigua |
| C05 | Desmarcar "Obligatorio" en un item y guardar | Se guarda como opcional |
| C05 | Consultar las versiones y la primera | Historial y solo lectura |
| C05 | Crear una lista sin plantilla y guardar dos items con el mismo código | Se abre el editor; el error sale junto al código; corregido, versión 1 |
| C06 | Items de número, fecha y texto en una plantilla, su lista y la ejecución | Cada uno con su campo; el resumen los cuenta en "Otras" |
| C07 | Plantilla con un elemento de tres características, lista e inspección | Se copian; al indicar 2 aparecen dos bloques |
| C07 | Completar con una característica obligatoria vacía y reducir la cantidad | No se completa e indica cuál; reducir pide confirmación |
