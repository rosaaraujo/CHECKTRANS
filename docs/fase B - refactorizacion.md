# CHECKTRANS - Fase B: Refactorización

Fase abierta el 12/12/2026. Corrige los fallos y completa lo que quedó a medias antes de añadir funcionalidad nueva.

El inventario y los fallos salen de **leer** el código: a la apertura de la fase no se había ejecutado la aplicación ni los tests (los tests se ejecutaron en B01: 179 en verde).

## Ciclo de trabajo

Cada punto se hace solo cuando se pide por su número, y de uno en uno:

1. Explicar el punto con detalle, añadir la explicación a su apartado y esperar confirmación.
2. Implementar.
3. Test nuevo o ajustado (patrón AAA).
4. `.\mvnw.cmd test`.
5. Anotar aquí estado, fecha, tests, notas y la comprobación en la aplicación (y en los `.md` afectados).
6. Enseñar el resultado. Commit solo si se pide.

**Estándares:** Controller → Service → Repository, DTOs, sin Lombok ni comentarios, inyección por constructor, Thymeleaf + Vanilla JS.

## Seguimiento

Estados: Pendiente, En curso, Hecho, Descartado. Los ficheros de cada punto están en su detalle.

| Punto | Título | Prioridad | Estado | Fecha | Tests | Notas |
|-------|--------|-----------|--------|-------|-------|-------|
| B00 | Abrir la Fase B en la documentación | Prep. | Hecho | 12/12/2026 | No aplica (solo documentación) | |
| B01 | Punto de partida | Prep. | Hecho | 12/12/2026 | 179 tests, 0 fallos (BUILD SUCCESS) | Rama `fase-b`: un commit con el trabajo pendiente y otro con la documentación de la Fase B |
| B02 | Editar una plantilla la deja vacía | 1 | Hecho | 12/12/2026 | `shouldCopyPhasesAndItemsToNewVersion_whenTemplateIsUpdated`; 180 en verde; comprobado en la app (perfil dev) | Se copian las fases e items de la versión activa. Las versiones ya vacías no se rellenan solas |
| B03 | No se puede guardar una ejecución con 2 o más fases | 1 | Hecho | 12/12/2026 | `shouldBindValuesById_whenIdsExceedListLimit` y `shouldSaveItems`; 181 en verde; guardado probado en el navegador con 2 fases | Se envían mapas por id |
| B04 | La lista nueva usa la última versión, no la activa | 1 | Hecho | 12/12/2026 | `shouldCopyItemsFromActiveVersion_whenLatestVersionIsNotActive`; 182 en verde | Consulta nueva `findFirstByTemplateIdAndActiveVersionTrue` en el repositorio de versiones |
| B05 | Borrar una lista con ejecuciones da error 500 | 1 | Hecho | 12/12/2026 | `shouldNotDeleteChecklist_whenItHasExecutions` y `shouldRedirectToDetailWithError_whenDeletingChecklistWithExecutions`; 184 en verde; probado en el navegador | Se impide el borrado y se avisa, para conservar el histórico (`ChecklistInUseException`) |
| B06 | El orden de fases e items de plantilla no está garantizado | 2 | Hecho | 12/12/2026 | `shouldLoadPhasesAndItemsByOrder_whenSavedOutOfOrder`; 185 en verde; comprobado en la app (perfil dev) | `@OrderBy` en fases de la versión e items de la fase |
| B07 | El resumen de una ejecución completada muestra siempre 0 | 2 | Hecho | 12/12/2026 | `shouldShowDetailPageForCompleted` comprueba que no hay `:has(`; 185 en verde; probado en el navegador | Se deja solo el recuento final del script |
| B08 | El error de código duplicado no se ve en cabeceras | 2 | Hecho | 12/12/2026 | `shouldReturnFormOnDuplicateCodeOnCreate` (cabeceras) comprueba `is-invalid`; 185 en verde; probado en el navegador | El mensaje sigue en inglés (B22) |
| B09 | Los errores de validación de listas salen como `{checklist.code.required}` | 2 | Hecho | 12/12/2026 | `shouldResolveAllValidationMessages_whenFieldsAreInvalid`; 186 en verde; probado en el navegador | Añadidos los 10 mensajes `checklist.*` en `ValidationMessages.properties` |
| B10 | Cada clic en "Ejecutar Lista" crea otra ejecución | 3 | Hecho | 12/12/2026 | `shouldReopenExecution_whenOneIsInProgress` y `shouldRedirectAfterStart` (POST); 187 en verde; probado en el navegador | Se inicia por POST y se reabre la ejecución en curso |
| B11 | Una ejecución completada todavía se puede modificar | 3 | Hecho | 12/12/2026 | `shouldNotSaveItems_whenExecutionIsCompleted`, `shouldNotComplete_whenExecutionIsAlreadyCompleted` y `shouldRedirectWithError_whenExecutionIsClosed`; 190 en verde; comprobado en la app (perfil dev) | `ExecutionClosedException`; se vuelve al detalle con un aviso |
| B12 | Se puede completar sin responder los items obligatorios | 3 | Hecho | 12/12/2026 | `shouldCopyRequiredToExecutionItems_whenStarting`, `shouldNotComplete_whenRequiredItemsArePending` y `shouldRedirectWithError_whenRequiredItemsArePending`; 193 en verde; probado en el navegador | Columna nueva `required` en `checklist_execution_items` (tenerla en cuenta en B28). NA cuenta como respuesta. Las ejecuciones ya iniciadas antes no la tienen |
| B13 | El estado de una lista admite cualquier salto | 3 | Hecho | 12/12/2026 | `shouldRejectStatusChange_whenTransitionIsNotAllowed` y `shouldRedirectWithError_whenStatusTransitionIsNotAllowed`; 195 en verde; probado en el navegador | El desplegable solo ofrece los estados siguientes. Aprobada y Rechazada son finales |
| B14 | Se pueden modificar fases e items de versiones antiguas | 3 | Hecho | 12/12/2026 | `shouldRejectChanges_whenVersionIsNotActive` (fases e items) y `shouldShowConflictPage_whenVersionIsNotActive`; 198 en verde; probado en el navegador | Página 409 (`InactiveVersionException`). Las pantallas de versiones antiguas siguen mostrando los botones |
| B15 | Vaciar "Orden" al editar una fase da error 500 | 4 | Hecho | 12/12/2026 | `shouldKeepCurrentOrder_whenOrderIsEmptyOnUpdate`; 199 en verde; comprobado en la app (perfil dev) | Sin orden, se conserva el actual |
| B16 | Lo mismo en items | 4 | Hecho | 12/12/2026 | `shouldKeepCurrentOrder_whenOrderIsEmptyOnUpdate`; 201 en verde; comprobado en la app (perfil dev) | Sin orden, se conserva el actual |
| B17 | Lo mismo en cabeceras | 4 | Hecho | 12/12/2026 | `shouldKeepCurrentOrder_whenOrderIsEmptyOnUpdate`; 201 en verde; comprobado en la app (perfil dev) | Sin orden, se conserva el actual |
| B18 | La miga "Versiones" en items lleva a otra plantilla | 4 | Hecho | 12/12/2026 | `shouldLinkVersionsOfTemplate_whenTemplateAndVersionIdsDiffer`; 202 en verde; comprobado en la app (perfil dev) | Las dos migas usan `templateId` |
| B19 | La paginación de listas se descoloca entre las tarjetas | 4 | Hecho | 12/12/2026 | `shouldPlacePaginationOutsideCardGrid`; 203 en verde; probado en el navegador | La paginación queda debajo de las tarjetas, fuera de la rejilla |
| B20 | No hay botón para desactivar una plantilla | 4 | Hecho | 12/12/2026 | `shouldOfferDeactivation_onlyWhenTemplateIsActive`; 204 en verde; probado en el navegador | Botón en el detalle, solo si está activa. No hay forma de reactivarla |
| B21 | Las plantillas inactivas se siguen ofreciendo al crear listas | 4 | Hecho | 12/12/2026 | `shouldOfferOnlyActiveTemplates_whenCreatingChecklist`, `shouldRedirectWithError_whenCreatingFromInactiveTemplate`; 206 en verde; probado en el navegador | El desplegable solo ofrece activas; "Crear Lista" en una inactiva avisa. El botón sigue visible |
| B22 | El mensaje de código duplicado sale en inglés | 4 | Hecho | 12/12/2026 | `DuplicateCodeExceptionTest`; 207 en verde; probado en el navegador | El mensaje nombra el recurso en español |
| B23 | Una URL inexistente devuelve 500 en vez de 404 | 4 | Hecho | 12/12/2026 | `shouldReturn404_whenUrlDoesNotExist`; 208 en verde; probado en el navegador | También los ficheros estáticos inexistentes dan 404 |
| B24 | Sobra `index.html` | 4 | Hecho | 12/12/2026 | Sin test nuevo (`HomeControllerTest` cubre la redirección); 208 en verde; enlaces probados en el navegador | Fichero borrado. Quedan sin uso `ChecktransProperties` y el estilo `mobile-stack` |
| B25 | Rellenar cabeceras: guardado | 5 | Hecho | 12/12/2026 | 4 de servicio y 2 de controlador; 214 en verde; comprobado por HTTP | `POST /checklists/{id}/headers`, solo en Borrador. Sin pantalla hasta B26 |
| B26 | Rellenar cabeceras: pantalla | 5 | Hecho | 12/12/2026 | 3 de servicio y 3 de controlador; 220 en verde; probado en el navegador | Columnas nuevas `required` y `options` en `checklist_header_values`. Las listas anteriores no exigen ninguna |
| B27 | Resultado duplicado | 5 | Hecho | 12/12/2026 | `shouldNotShowAResultForChecklistItems`; 219 en verde; probado en el navegador | Opción A: quitado de entidad, DTO, servicio, alta y detalle. Se eliminan 2 tests que solo probaban ese campo |
| B28 | PostgreSQL no arranca con la base vacía | 5 | Hecho | 12/12/2026 | `shouldMatchEntities_whenSchemaIsCreatedByMigrations`; 220 en verde; probado con PostgreSQL 16 en Docker | Flyway con `V1__esquema.sql`; borrado `sql/init.sql`. Sin datos previos que adaptar |
| B29 | Poner al día la documentación | 5 | Hecho | 12/12/2026 | Sin tests: solo documentación | Numeración de fases de `docs/AGENTS.md`; autenticación pasa a Fase 13 |
| B30 | Tres pantallas no cargan su script | 1 | Hecho | 12/12/2026 | `shouldShowExecutePageForInProgress` y los dos `shouldShowCreateForm` comprueban el script; 181 en verde; las tres pantallas probadas en el navegador | Detectado al probar B03. Los scripts van dentro del fragmento de contenido |
| B31 | Una petición mal formada devuelve 500 | 4 | Hecho | 12/12/2026 | 3 en `GlobalExceptionHandlerTest`; 223 en verde; probado en el navegador | 405, 404 y 400, con `error/405.html` y `error/400.html`. Un número de página negativo sigue dando 500 |

## A. Hecho y sin modificación propuesta

**Base técnica**
- Maven + wrapper, Java 21, Spring Boot 3.4.4.
- Perfiles `dev` y `test` con H2.
- JaCoCo y Surefire configurados.
- `Dockerfile` multi-etapa.
- 179 tests, todos en verde (ejecutados en B01).

**Plantillas**
- Listado paginado con búsqueda por nombre.
- Alta con creación automática de la versión 1.
- Pantalla de detalle y formulario de edición (el guardado se corrige en B02).
- Código único con error junto al campo.

**Versiones**
- Historial y detalle de cada versión.

**Fases**
- Listado, alta, edición y borrado (con sus items).
- Subir y bajar.
- Orden automático en el alta.
- Código único por versión, con error junto al campo.

**Items**
- Listado, alta, edición y borrado.
- Subir y bajar.
- Orden automático.
- Código único por fase, con error junto al campo.
- Marca de obligatorio.

**Cabeceras**
- Listado, alta, edición y borrado.
- Tipos texto, número, fecha y selección; el campo de opciones aparece solo en selección (corregido en B30).
- Orden automático.

**Listas**
- Alta manual o desde plantilla, con copia de items y cabeceras.
- Envío de elementos extra en el formulario (botones de añadir y quitar corregidos en B30).
- La plantilla seleccionada se conserva si hay errores (R005).
- Detalle agrupado por fases.
- Tarjetas con contadores (R006).
- Búsqueda por inspector.

**Ejecuciones**
- Listado paginado.
- Pantalla de valoración SI/NO/NA (contador y botón de completar corregidos en B30).
- Consulta de una ejecución completada (resumen corregido en B07).

**Interfaz**
- Layout, navbar, footer y mensajes flash.
- Sidebar de plantilla (R004).
- Tablas adaptables a móvil.
- Páginas de error 404, 409 y 500.

---

## B. Cambios propuestos, por prioridad

Las rutas son relativas a `src/main/java/es/araujo/checktrans/` y `src/main/resources/templates/`; los tests, a `src/test/java/es/araujo/checktrans/`.

### Preparación

**B00. Abrir la Fase B en la documentación** (sin código)
- Crear `docs/fase B - refactorizacion.md`: una fila por punto con estado, fecha, ficheros, tests y notas.
- Crear `CLAUDE.md` (hoy no existe): importa `@AGENTS.md`, para que se siga cargando, y describe la Fase B y el ciclo de trabajo.
- Añadir la Fase B a `AGENTS.md`, `docs/AGENTS.md` y `docs/roadmap.md`.

**B01. Punto de partida**
- Ejecutar los tests y anotar el resultado real.
- Commitear en una rama los 10 ficheros pendientes.

### Prioridad 1: se pierden datos o no se puede trabajar

**B02. Editar una plantilla la deja vacía**
- Problema: al guardar se crea una versión nueva sin fases ni items y queda activa.
- Cambio: copiar fases e items (con opciones) a la versión nueva.
- Ficheros: `service/ChecklistTemplateService.java`; test `service/ChecklistTemplateServiceTest.java`.

**B03. No se puede guardar una ejecución con 2 o más fases**
- Problema: los campos se numeran `items[fase*1000+i]` y Spring admite como máximo 256 posiciones.
- Cambio: enviar mapas por id (`items[id]`, `phaseObservations[id]`).
- Ficheros: `dto/ExecutionSaveDTO.java`, `service/ChecklistExecutionService.java`, `execution/execute.html`; tests de servicio y controlador de ejecución.

**B04. La lista nueva usa la última versión, no la activa**
- Cambio: buscar la versión marcada como activa.
- Ficheros: `service/ChecklistService.java`; `service/ChecklistServiceTest.java`.

**B05. Borrar una lista con ejecuciones da error 500**
- Cambio: impedir el borrado y avisar (conserva el histórico).
- Ficheros: `repository/ChecklistExecutionRepository.java`, `service/ChecklistService.java`, `controller/ChecklistController.java`; `service/ChecklistServiceTest.java`.

**B30. Tres pantallas no cargan su script** (detectado al probar B03)
- Problema: el `<script>` está fuera de `layout:fragment="content"` y el layout lo descarta. No funcionan "Completar Ejecución" ni el resumen en vivo, "Añadir Elemento" en listas, ni el campo de opciones en cabeceras de selección.
- Cambio: meter cada script dentro del fragmento de contenido.
- Ficheros: `execution/execute.html`, `checklist/form.html`, `header/form.html`; sus 3 tests de controlador.

### Prioridad 2: resultados incorrectos

**B06. El orden de fases e items de plantilla no está garantizado**
- Problema: al copiar a una lista se puede ignorar la reordenación.
- Cambio: `@OrderBy` en las colecciones.
- Ficheros: `domain/template/ChecklistTemplateVersion.java`, `domain/template/ChecklistPhase.java`; `repository/template/ChecklistTemplateRepositoryTest.java`.

**B07. El resumen de una ejecución completada muestra siempre 0**
- Problema: el script usa un selector CSS no válido (`:has(~)`) y se interrumpe.
- Cambio: dejar solo el recuento final.
- Ficheros: `execution/detail.html`. Prueba en navegador.

**B08. El error de código duplicado no se ve en cabeceras**
- Problema: a los campos les falta `is-invalid` y Bootstrap oculta el mensaje (R001 sin cumplir aquí).
- Ficheros: `header/form.html`; `controller/ChecklistTemplateHeaderControllerTest.java`.

**B09. Los errores de validación de listas salen como `{checklist.code.required}`**
- Cambio: añadir los mensajes `checklist.*` que faltan.
- Ficheros: `src/main/resources/ValidationMessages.properties`; `dto/ChecklistCreateDTOTest.java`.

### Prioridad 3: reglas de negocio

**B10. Cada clic en "Ejecutar Lista" crea otra ejecución**
- Cambio: iniciar por POST y reabrir la ejecución en curso si existe.
- Ficheros: `controller/ChecklistExecutionController.java`, `service/ChecklistExecutionService.java`, `checklist/detail.html`; sus 2 tests.

**B11. Una ejecución completada todavía se puede modificar**
- Cambio: el servicio rechaza guardar o completar si ya está cerrada.
- Ficheros: `service/ChecklistExecutionService.java`; su test.

**B12. Se puede completar sin responder los items obligatorios**
- Cambio: copiar `required` al item de ejecución y validarlo al completar, con aviso.
- Ficheros: `domain/ChecklistExecutionItem.java`, `service/ChecklistExecutionService.java`, `controller/ChecklistExecutionController.java`; test de servicio. Depende de B03.

**B13. El estado de una lista admite cualquier salto**
- Cambio: aplicar DRAFT → COMPLETED → APPROVED o REJECTED (`docs/domain-model.md`).
- Ficheros: `service/ChecklistService.java`, `controller/ChecklistController.java`, `checklist/detail.html`; test de servicio.

**B14. Se pueden modificar fases e items de versiones antiguas**
- Cambio: solo la versión activa admite cambios.
- Ficheros: `service/ChecklistPhaseService.java`, `service/ChecklistItemService.java`; sus 2 tests. Hacer después de B02.

### Prioridad 4: fallos menores

**B15. Vaciar "Orden" al editar una fase da error 500.** Conservar el orden actual. `ChecklistPhaseService` y su test.

**B16. Lo mismo en items.** `ChecklistItemService` y su test.

**B17. Lo mismo en cabeceras.** `ChecklistTemplateHeaderService` y su test.

**B18. La miga "Versiones" en items lleva a otra plantilla** (usa el id de versión). `item/list.html`, `item/form.html`.

**B19. La paginación de listas se descoloca entre las tarjetas.** `checklist/list.html`.

**B20. No hay botón para desactivar una plantilla** (el endpoint ya existe). `template/detail.html`.

**B21. Las plantillas inactivas se siguen ofreciendo al crear listas.** `controller/ChecklistController.java` y su test.

**B22. El mensaje de código duplicado sale en inglés.** `exception/DuplicateCodeException.java` y su test.

**B23. Una URL inexistente devuelve 500 en vez de 404.** `exception/GlobalExceptionHandler.java` y su test.

**B24. Sobra `index.html`** desde que `/` redirige a las listas. Borrar el fichero.

*Qué es.* `src/main/resources/templates/index.html` era la portada: versión de la aplicación y dos botones, "Ver Listas" y "Nueva Lista".

*Por qué sobra.* Desde B01, `HomeController` responde a `/` redirigiendo a `/checklists` y ningún controlador devuelve ya esa vista. Los enlaces "Inicio" apuntan a `/`, así que llevan a las listas.

*Consecuencias de dejarlo.* Ninguna para quien usa la aplicación: no se puede llegar a esa pantalla. Confunde al leer el código y usa un dato (`appVersion`) que ya nadie rellena.

*Qué se hará.* Borrar el fichero y quitarlo del árbol de `docs/AGENTS.md`. No lleva test nuevo: `HomeControllerTest` ya comprueba la redirección. Se comprobará que `/` y los enlaces "Inicio" siguen llevando a las listas.

*Qué no incluye.* La clase `ChecktransProperties` quedó sin uso con el mismo cambio, y la regla CSS `mobile-stack` solo la usaba la portada. Los estilos `stat-*` siguen en uso en `demo-ui.html`.

**B31. Una petición mal formada devuelve 500** (detectado al explicar B23). `exception/GlobalExceptionHandler.java` y su test.

*Qué pasa.* La aplicación contesta "500 · Ha ocurrido un error inesperado" a peticiones que están mal hechas, como si hubiera fallado ella. El número de la respuesta indica de quién es el problema: los 400 son de la petición y los 500 del servidor.

*Por qué.* `GlobalExceptionHandler` tiene un método que recoge cualquier excepción sin tratamiento propio (`Exception.class`) y responde 500. Spring ya distingue estos errores con sus excepciones, pero caen en ese método general. B23 sacó de ahí solo las URL inexistentes.

*Casos,* reproducidos el 12/12/2026 en la aplicación (perfil `dev`):

| Caso | Ejemplo | Excepción | Hoy | Debe dar |
|---|---|---|---|---|
| Abrir por dirección (GET) una ruta que solo admite POST | `/executions/start/1`, `/checklists/1/delete`, `/checklists/1/status`, `/templates/1/deactivate` | `HttpRequestMethodNotSupportedException` | 500 | 405 |
| Texto donde la ruta espera un número | `/templates/abc`, `/checklists/abc` | `MethodArgumentTypeMismatchException` | 500 | 404 |
| Texto en un parámetro numérico | `/checklists?page=abc` | `MethodArgumentTypeMismatchException` | 500 | 400 |

*Cuándo ocurre.* Al escribir o retocar la dirección a mano, o con un enlace guardado antiguo (hasta B10, "Ejecutar Lista" era un enlace GET). Con los botones de la aplicación no ocurre.

*Consecuencias.* No se pierden ni se modifican datos. La pantalla parece una avería y el registro anota "Unexpected error" con la traza completa, lo que puede ocultar fallos reales.

### Prioridad 5: completar lo que quedó a medias

**B25. Rellenar cabeceras: guardado.** Hoy se copian a la lista pero quedan "Pendiente". `dto/` (nuevo DTO), `ChecklistService`, `ChecklistController` y sus tests.

*Qué son.* Los datos generales que la plantilla pide en cada lista (por ejemplo matrícula, conductor o kilómetros), cada uno de tipo texto, número, fecha o selección.

*Qué pasa hoy.* Al crear una lista desde una plantilla, `ChecklistService` copia cada cabecera con el valor vacío. No hay ninguna operación que lo rellene: ni servicio, ni ruta, ni campo en pantalla. El detalle de la lista muestra "Pendiente" para siempre.

*Qué hará B25.* La parte del servidor:
- DTO nuevo con los valores por id (`values[id]`).
- Método en `ChecklistService` que guarda los valores de las cabeceras de esa lista. Ignora ids de otras listas y guarda vacío como sin valor.
- Rechaza con aviso un número o una fecha que no lo sean.
- Ruta `POST /checklists/{id}/headers` en `ChecklistController`.

*Qué no incluye.* Los campos en pantalla, la comprobación de obligatorias y las opciones de selección son de B26. Hasta entonces no se nota nada al usar la aplicación; se comprobará con tests y peticiones HTTP.

*A decidir.* En qué estados se pueden cambiar los valores. Propuesta: solo en Borrador, igual que una ejecución completada ya no se modifica (B11).

*Para B26.* La copia en la lista no guarda si la cabecera es obligatoria ni sus opciones; habrá que copiarlas (como se hizo con los items en B12) o leerlas de la plantilla, que puede haber cambiado.

**B26. Rellenar cabeceras: pantalla,** con validación de obligatorias y opciones de selección. `checklist/detail.html`. Depende de B25.

*Qué pasa hoy.* El bloque "Datos de Cabecera" del detalle de una lista solo muestra texto ("Pendiente" o el valor). B25 ya guarda, pero no hay dónde escribir.

*Qué hará B26.*
- En una lista en Borrador, el bloque pasa a ser un formulario hacia `POST /checklists/{id}/headers`: campo de texto, número, fecha o desplegable según el tipo, con botón "Guardar datos".
- Fuera de Borrador se sigue viendo como texto, con las fechas como `dd/MM/yyyy`.
- Las obligatorias se marcan con asterisco.
- No se puede pasar la lista a Completada si falta una obligatoria; avisa de cuáles.

*Ficheros.* Son más que `detail.html`: la copia de la cabecera en la lista no guarda hoy si es obligatoria ni sus opciones. Hay que añadir ambos datos a `ChecklistHeaderValue` y a su DTO, copiarlos al crear la lista, comprobar las obligatorias en `ChecklistService.updateStatus` y sus tests. Añade dos columnas en la base de datos (a tener en cuenta en B28).

*Efecto en listas ya creadas.* No tienen esos datos: ninguna cabecera será obligatoria y las de selección se rellenarán como texto.

*A decidir.* Cuándo exigir las obligatorias. Propuesta: al pasar a Completada, para poder guardar a medias. La otra opción es exigirlas cada vez que se guarda.

**B27. Resultado duplicado.** La lista guarda Correcto/Incorrecto y la ejecución SI/NO/NA, sin relación. Propongo quitar el de la lista: `checklist/form.html`, `checklist/detail.html`, `static/js/checklist-form.js`. **Requiere tu decisión.**

*Qué pasa hoy.* Hay dos sitios para el resultado de un elemento:
- **Ejecución** (SI/NO/NA): se valora con "Ejecutar Lista", admite repetirse y queda cerrada al completarla.
- **Lista** (`isPass`, Correcto/Incorrecto): solo se puede elegir al crear la lista, y solo en los elementos añadidos a mano. No se puede cambiar después.

La ejecución no escribe nada en la lista. Por eso el detalle de una lista muestra "Pendiente" en los elementos de plantilla aunque se hayan ejecutado todos.

*Opciones.*
- **A. Quitar el resultado de la lista** (recomendada). La lista dice qué hay que revisar y la ejecución, cómo salió. Se quitan el desplegable del alta (y su JavaScript) y la columna del detalle, además del campo en DTO, entidad y servicio.
- **B. Mostrar en la lista el de la última ejecución completada.** Se quita el desplegable del alta y la columna pasa a leer la ejecución. Más código.
- **C. Dejarlo como está.**

*Efecto de A.* Los Correcto/Incorrecto ya guardados en elementos manuales dejan de verse. En PostgreSQL la columna quedaría sin uso (a tener en cuenta en B28).

**B28. PostgreSQL no arranca con la base vacía.** `ddl-auto: validate` sin esquema y `sql/init.sql` obsoleto. Propongo Flyway: `pom.xml`, `application.yml`, script inicial nuevo, borrar `sql/init.sql`. **Requiere tu visto bueno** (dependencia nueva). Súbelo a prioridad 1 si vas a desplegar pronto.

*Qué pasa.* La configuración principal (`application.yml`, la que usa Docker) apunta a PostgreSQL con `ddl-auto: validate`: la aplicación no crea ni cambia tablas, solo comprueba que existan y coincidan. Nada las crea. `sql/init.sql` solo tiene 2 de las 11 tablas, con columnas antiguas, y `docker-compose.yml` ni siquiera lo ejecuta. Con una base vacía, la aplicación no arranca. (Deducido del código; no se ha probado con PostgreSQL.)

*A quién afecta.* A cualquier despliegue real. No afecta al perfil `dev` ni a los tests, que usan H2 en memoria y crean las tablas al arrancar.

*Qué hará B28.* Añadir Flyway, que ejecuta en orden unos scripts SQL versionados y recuerda cuáles ya se aplicaron:
- Dependencias `flyway-core` y `flyway-database-postgresql` en `pom.xml` (versión gestionada por Spring Boot).
- Script inicial `V1__esquema.sql` con las 11 tablas tal como están ahora, incluidas las columnas añadidas en B12 y B26 y sin `is_pass` (B27).
- Flyway desactivado en `dev` y tests.
- Borrar `sql/init.sql`.
- Verificación: `docker compose up --build` con un volumen vacío y recorrido básico.

*Consecuencia a partir de entonces.* Cada cambio en una entidad necesitará un script nuevo (`V2__...`).

*Alternativas.* `ddl-auto: update` (Hibernate crea las tablas solo, sin dependencias nuevas; no renombra ni borra, y no deja historial) o mantener a mano `init.sql`.

*Necesita.* Visto bueno para las dependencias y saber si existe alguna base PostgreSQL con datos: si la hay, hace falta además adaptarla y el script inicial no basta.

*Decidido.* Flyway, el 12/12/2026. No hay datos anteriores.

**B29. Poner al día la documentación:** numeración de fases, versión y la "API REST" que figura como hecha y no existe. `docs/AGENTS.md`, `docs/roadmap.md`, `docs/architecture.md`, `README.md`.

*Qué pasa.* La documentación se contradice y ya no describe el proyecto. No afecta a la aplicación, pero confunde a quien la retoma (persona o asistente).

*Detectado el 12/12/2026:*

| Dónde | Dice | Realidad |
|---|---|---|
| `docs/AGENTS.md` | Fases e items se gestionan "vía REST API con modales" | No hay API REST ni modales |
| `docs/AGENTS.md`, `roadmap.md` | Numeración de fases distinta (la 6 es versionado en uno y autenticación en otro; `roadmap.md` se contradice a sí mismo) | Falta una sola numeración |
| `docs/AGENTS.md` | La ejecución está en "Funcionalidades Pendientes" | Está hecha; faltan firma, PDF y Excel |
| `docs/AGENTS.md` | Las listas se editan y se buscan por matrícula | No se editan; se buscan por inspector |
| `roadmap.md`, `architecture.md` | 109 tests; "Fase 7 completada" | 220 tests; Fase B |
| `README.md` | Paquetes `model/` y `mapper/` | Están vacíos; las entidades están en `domain/` |
| `checktrans.yml` | Versión 1.0.0 | El `pom.xml` dice 2.0.0-SNAPSHOT |

*Qué hará B29.* Corregir `docs/AGENTS.md`, `docs/roadmap.md`, `docs/architecture.md` y `README.md`. Solo documentación: sin cambios de código ni tests.

*A decidir.* Qué numeración de fases vale. Propuesta: la de `docs/AGENTS.md`, que sigue lo que realmente se hizo, dejando la autenticación como fase pendiente con número nuevo.

*Qué no incluye.* La versión de `checktrans.yml` (nadie la usa desde B24) ni borrar los paquetes vacíos.

---

## C. Planteado y sin empezar (fuera de la Fase B)

Son funcionalidades nuevas; se detallan cuando toque.

- Firma digital en canvas.
- Informes en PDF y Excel.
- Filtro en el histórico y dashboard de KPIs.
- Resto de tipos de item (hoy solo `YES_NO_NA`).
- Cambio de estado de versiones (VERIFICADA, COMPROBADA, ANULADA).
- Usuarios, login y roles.
- API REST, notificaciones y despliegue en Railway.

## Verificación

- Por punto: `.\mvnw.cmd test` en verde.
- Si el punto se ve en pantalla: `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=dev'` y comprobación en el navegador.
- B28: `docker compose up --build` con volumen vacío.

## Comprobaciones en la aplicación

Qué se hizo, además de los tests automáticos, para dar por bueno cada punto. Los puntos B02 a B19 y B30 están reconstruidos a partir de la sesión del 12/12/2026. No se guardan capturas. Cada punto nuevo añade aquí su fila.

**Preparación:** aplicación compilada, perfil `dev` (H2 en memoria), puerto 8099. Datos creados con peticiones HTTP: plantilla T1 con las fases F1 y F2, un item obligatorio en cada una (Elemento1 y Elemento2) y la lista CT1.

**Cómo se comprobó:**

- **Clic:** navegador integrado de Claude, pulsando los controles.
- **Código:** navegador integrado, enviando el formulario o pulsando con JavaScript. Comprueba la respuesta, no que el control se pueda pulsar.
- **HTTP:** peticiones directas, sin mirar pantallas.

Los avisos de confirmación se dieron siempre por aceptados con JavaScript.

**Sin probar:** móvil y otros tamaños de ventana, otros navegadores y PostgreSQL.

| Punto | Cómo | Pasos | Resultado |
|---|---|---|---|
| B02 | HTTP | Editar la plantilla y crear una lista desde ella | La versión nueva tiene F1 y F2; la lista sale con las dos fases y sus items |
| B03 | Clic | Ejecutar CT1: Elemento1 SI, Elemento2 NO, observaciones de fase y de item; "Guardar Progreso". Después, completar por HTTP | Se guarda y se conserva todo; el detalle muestra los datos |
| B04 | No probado | Desde la aplicación no se puede activar una versión antigua | Cubierto solo por test |
| B05 | Clic y HTTP | "Eliminar Lista" en una lista con ejecución (clic); borrar una sin ejecuciones (HTTP) | La primera se conserva con aviso; la segunda se borra |
| B06 | HTTP | Subir la fase 2, crear otra lista y ejecutarla | Elemento2 sale primero en la lista y en la ejecución |
| B07 | Código | Completar con Elemento1 NA y Elemento2 sin responder; abrir el detalle. Desde B12 hace falta que Elemento2 no sea obligatorio | Resumen: SI 0, NO 0, NA 1, Pendientes 1 |
| B08 | Código | Crear la cabecera H1 y enviar otra con el mismo código | Campo marcado en rojo con el mensaje |
| B09 | Código | Enviar vacío el formulario de nueva lista, saltando la validación del navegador | Mensajes en español en código, inspector y fecha. Los demás mensajes, solo por test |
| B10 | Clic | "Ejecutar Lista" dos veces en CT1 | Las dos llevan a la misma ejecución; el listado muestra una |
| B11 | HTTP | Completar con SI y después guardar y completar con NO | Aviso en ambos casos; sigue "Correcto" |
| B12 | Código | Marcar solo Elemento1 y completar; marcar Elemento2 NA y completar | Primero avisa de que falta Elemento2 y conserva lo marcado; después se completa |
| B13 | Código y HTTP | Pasar CT1 a Completada y a Aprobada; pedir por HTTP la vuelta a Borrador | El desplegable solo ofrece los estados siguientes y desaparece al final; la vuelta se rechaza |
| B14 | HTTP y código | Editar la plantilla; añadir fase y subir item en la versión 1, añadir fase en la 2; borrar una fase de la 1 desde la pantalla | La versión 1 responde 409; la 2 admite cambios |
| B15 | HTTP | Renombrar la fase 2 con "Orden" vacío | Se guarda y conserva el orden 2 |
| B16 | HTTP | Editar el item de la fase 1 con "Orden" vacío | Se guarda y conserva el orden 1 |
| B17 | HTTP | Editar la cabecera H1 con "Orden" vacío | Se guarda y conserva el orden 1 |
| B18 | HTTP | Con dos plantillas, una editada, seguir la miga "Versiones" desde los items de cada una | Cada una llega a su propio historial |
| B19 | Código | Crear 11 listas y abrir `/checklists` y `/checklists?page=1` por dirección, sin pulsar la paginación | Paginación debajo de las tarjetas en las dos páginas |
| B30 | Clic y código | Ejecución: marcar y "Completar" (clic). Nueva lista: añadir dos filas (clic) y quitar una (código). Cabecera: elegir SELECT y después TEXT (código) | El resumen cuenta y se completa; las filas se añaden y se quitan; "Opciones" aparece y se oculta |
| B20 | Clic | Abrir el detalle de T1 y pulsar "Desactivar"; volver al detalle | Aviso y plantilla "NO" activa en el listado; el botón desaparece |
| B21 | Clic y código | Con T1 desactivada (HTTP) y T2 activa: leer el desplegable de nueva lista (código); pulsar "Crear Lista" en el detalle de T1 (clic) | El desplegable solo ofrece T2; T1 muestra el aviso y no abre el formulario |
| B22 | Clic | Crear una plantilla con el código de otra existente (campos rellenados con código, botón "Guardar Plantilla" con clic) | "Ya existe una plantilla con el código 'T1'" junto al campo. Fases, items, cabeceras y listas, solo por test |
| B23 | Clic y HTTP | Abrir `/no-existe` y pulsar "Volver a Listas"; pedir por HTTP otra URL y un CSS inexistentes | Responden 404 con la página de no encontrado; el botón lleva a las listas |
| B24 | Clic y HTTP | Pedir `/` por HTTP; en Plantillas, pulsar "Inicio" en la barra superior y en la miga | Las tres llevan a `/checklists` |
| B25 | HTTP | Cabeceras de texto, número y fecha en T1 y lista CT2 desde ella. Guardar valores válidos; enviar un número no válido; completar la lista e intentar cambiar | Se guardan y el detalle los muestra; con error o fuera de Borrador avisa y no cambia nada |
| B26 | Clic y código | Cabeceras Matrícula (obligatoria), Kilómetros, Caducidad y Turno (selección, obligatoria); lista CT2. Rellenar (código) y guardar (clic) sin Turno; completar (clic); elegir Turno, guardar y completar | Primero avisa de que falta Turno; después se completa y los datos quedan como texto, con la fecha `31/12/2026` |
| B27 | Clic y código | Nueva lista sin plantilla: "Añadir Elemento" (clic), rellenar (código), "Guardar Lista" (clic); ver su detalle y el de CT1 | La fila manual no tiene desplegable de resultado y la tabla del detalle no tiene columna "Resultado" |
| B28 | Docker y HTTP | `docker compose up --build` con volumen nuevo. Crear plantilla, cabeceras, fase e item; editar la plantilla; crear lista, guardar cabeceras, ejecutar, completar y cambiar el estado; reiniciar la aplicación | Arranca, Flyway aplica V1 (11 tablas), los datos quedan guardados sin errores en el registro y al reiniciar no migra de nuevo |
| B29 | No aplica | Revisar que los encabezados de fases coinciden, que los ficheros del árbol de `docs/AGENTS.md` existen y que no quedan las afirmaciones erróneas | Sin contradicciones en lo detectado; no se ejecutó la aplicación |
| B31 | HTTP y navegador | Pedir las rutas de la tabla de B31; abrir `/executions/start/1` y `/checklists?page=abc` en el navegador | Responden 405, 404 y 400 con su página; solo queda un "Unexpected error" en el registro, el de `?page=-1` |
