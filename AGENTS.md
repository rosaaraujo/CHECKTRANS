# Proyecto CHECKTRANS - Memoria de Agente

## Fase actual

**Fase G** (despliegue): G1 a G4 hechos; G5 instalado en GitHub y el VPS, pendiente de ver llegar solo un cambio; `docs/fase G - despliegue.md`.

**Fase I** (API): completada (I1 a I5); `docs/fase I - API.md`.

**Fase H** (informes y dashboard): completada (H1 a H5); `docs/fase H - informes.md`.

**Fase F** (cambios de diseño): completada (F1 a F6); `docs/fase F - diseño.md`.

**Fase E** (autenticación): completada (E1 a E6); `docs/fase E - autenticacion.md`. Cada punto, con el mismo ciclo de trabajo.

**Fase D**: D1 (crear desde JSON) y D2 (ejecuciones por API) hecho: `docs/fase D - importacion JSON.md`.

**Fase C (cambios conceptuales y de diseño)**: plantillas y listas en una sola página, listas versionadas y ejecución por inspecciones. Completada: puntos C01-C07 y seguimiento en `docs/fase C - cambios conceptuales.md`. Cada punto se hace solo cuando se pide, de uno en uno.

La Fase B (refactorización, B00-B31) está completada: `docs/fase B - refactorizacion.md`.

## Requisitos implementados

La Fase C (C01) unificó la plantilla en una sola página: ya no existen los controladores, servicios ni vistas separadas de cabeceras, fases e items que citan R001 a R004. R001 (código duplicado junto al campo) se mantiene en el editor, R002 pasa a ser el orden de las filas en pantalla y R003 y R004 quedan sin efecto.

### R001 - Códigos únicos con mensaje inline
**Descripción**: Validar que los códigos de plantillas de checklist, fases, items, cabeceras y checklists sean únicos en su ámbito (global o por padre). Mostrar el mensaje de error junto al campo en el formulario, no en una página de error aparte.

**Implementación**:
- `DuplicateCodeException` (ya existía) ampliado con constructor de 2 argumentos `(resourceName, code)`
- Todos los servicios (`ChecklistTemplateService`, `ChecklistPhaseService`, `ChecklistItemService`, `ChecklistTemplateHeaderService`, `ChecklistService`) lanzan esta excepción si el código ya existe
- Todos los controladores capturan `DuplicateCodeException` en sus métodos POST de crear/editar y llaman a `result.rejectValue("code", "duplicate", e.getMessage())` para mostrar el error inline en el campo `code` del formulario
- El `GlobalExceptionHandler` sigue manejando `DuplicateCodeException` como fallback (página 409) por si algún controlador no lo captura

**Archivos modificados**:
- `exception/DuplicateCodeException.java` — nuevo constructor 2-arg
- `service/ChecklistTemplateService.java` — usa 2-arg constructor
- `service/ChecklistService.java` — usa 2-arg constructor
- `service/ChecklistPhaseService.java` — usa 2-arg constructor
- `service/ChecklistItemService.java` — usa 2-arg constructor
- `service/ChecklistTemplateHeaderService.java` — usa 2-arg constructor
- `controller/ChecklistTemplateController.java` — catch DuplicateCodeException en create y update
- `controller/ChecklistPhaseController.java` — catch DuplicateCodeException en create y update
- `controller/ChecklistItemController.java` — catch DuplicateCodeException en create y update
- `controller/ChecklistTemplateHeaderController.java` — catch DuplicateCodeException en create y update
- `controller/ChecklistController.java` — catch DuplicateCodeException en create

### R002 - Orden automático en altas
**Descripción**: Al crear un nuevo elemento (fase, item, cabecera), asignar automáticamente el siguiente número de orden (max + 1) según los existentes. El campo de orden se oculta en el formulario de creación y solo se muestra en edición.

**Implementación**:
- En `ChecklistPhaseService.create()`: si `phaseOrder` es null, se obtiene el máximo de `findTopByVersionIdOrderByPhaseOrderDesc` y se asigna `max + 1`
- En `ChecklistItemService.create()`: igual con `findTopByPhaseIdOrderByItemOrderDesc`
- En `ChecklistTemplateHeaderService.create()`: igual con `findTopByTemplateIdOrderByHeaderOrderDesc` (método añadido al repositorio)
- Los DTOs correspondientes ya no tienen `@NotNull` en el campo de orden
- Las vistas `phase/form.html`, `item/form.html`, `header/form.html` ocultan el campo "Orden" cuando se está creando (`th:if="${phaseId != null}"`, etc.)

**Archivos modificados**:
- `dto/ChecklistPhaseCreateDTO.java` — removido `@NotNull` de `phaseOrder`
- `dto/ChecklistTemplateItemCreateDTO.java` — removido `@NotNull` de `itemOrder`
- `dto/ChecklistTemplateHeaderCreateDTO.java` — removido `@NotNull` de `headerOrder`
- `service/ChecklistPhaseService.java` — auto-asigna phaseOrder si null
- `service/ChecklistItemService.java` — auto-asigna itemOrder si null
- `service/ChecklistTemplateHeaderService.java` — auto-asigna headerOrder si null
- `repository/template/ChecklistTemplateHeaderRepository.java` — añadido `findTopByTemplateIdOrderByHeaderOrderDesc`
- `templates/phase/form.html` — oculta orden en creación
- `templates/item/form.html` — oculta orden en creación
- `templates/header/form.html` — oculta orden en creación

### R003 - Arreglo formulario de cabeceras (th:field)
**Descripción**: El formulario de cabeceras usaba `name="code"` + `th:value` en lugar de `th:field`, lo que impedía el binding correcto con Spring MVC y la visualización de errores inline. Se ha corregido para usar `th:field="*{...}"` en todos los campos.

**Archivos modificados**:
- `templates/header/form.html` — todos los campos cambiados a `th:field`

## Tests

### Tests de servicio (AAA pattern, `@ExtendWith(MockitoExtension.class)`)
- `ChecklistPhaseServiceTest`:
  - `shouldAutoAssignPhaseOrderWhenNull` — crea fase sin orden, espera max+1
  - `shouldAutoAssignPhaseOrderOneWhenNoPhases` — sin fases previas, espera orden=1
- `ChecklistItemServiceTest`:
  - `shouldAutoAssignItemOrderWhenNull` — crea item sin orden, espera max+1
  - `shouldAutoAssignItemOrderOneWhenNoItems` — sin items previos, espera orden=1
- `ChecklistTemplateHeaderServiceTest` (nuevo archivo, 11 tests):
  - CRUD completo, auto-asignación de orden, duplicado de código en create y update

### Tests de controlador (`@WebMvcTest`, `@MockitoBean`)
- `ChecklistTemplateControllerTest`:
  - `shouldReturnFormOnDuplicateCodeOnCreate` — DuplicateCodeException devuelve formulario
  - `shouldReturnFormOnDuplicateCodeOnUpdate` — idem en edición
- `ChecklistPhaseControllerTest`:
  - `shouldReturnFormOnDuplicateCodeOnCreate` — DuplicateCodeException devuelve formulario con versión
  - `shouldReturnFormOnDuplicateCodeOnUpdate` — idem en edición con phaseId
- `ChecklistItemControllerTest`:
  - `shouldReturnFormOnDuplicateCodeOnCreate` — DuplicateCodeException devuelve formulario con fase
  - `shouldReturnFormOnDuplicateCodeOnUpdate` — idem en edición con itemId
- `ChecklistTemplateHeaderControllerTest` (nuevo archivo, 10 tests):
  - CRUD completo + DuplicateCodeException en create y update + validación
- `ChecklistControllerTest`:
  - `shouldReturnFormOnDuplicateCodeOnCreate` — DuplicateCodeException devuelve formulario
  - `shouldReturnFormOnDuplicateCodeOnCreateWithTemplate` — DuplicateCodeException con templateId preserva selectedTemplate

### R004 - Sidebar persistente en vistas de configuración
**Descripción**: Las vistas de detalle/edición de plantillas, versiones, cabeceras, fases, items y checklists muestran un sidebar persistente con accesos directos a todas las secciones configurables de la plantilla.

**Implementación**:
- Fragmento `fragments/template-actions.html` reutilizable con parámetros `templateId`, `versionId`, `phaseId`, `activePage`
- El sidebar se incluye en todas las vistas usando `th:replace`
- El enlace "Fases" se muestra solo si `versionId != null`; el enlace "Items" solo si `versionId != null and phaseId != null`
- El sidebar se oculta completamente en formularios de creación de plantilla (`th:if="${templateId != null}"`)

**Archivos**:
- `fragments/template-actions.html` — fragmento del sidebar
- `template/detail.html`, `form.html`, `versions.html`, `version-detail.html` — sidebar integrado
- `header/list.html`, `form.html` — sidebar integrado
- `phase/list.html`, `form.html` — sidebar integrado
- `item/list.html`, `form.html` — sidebar integrado
- `checklist/form.html` — sidebar condicional a selectedTemplate

### R005 - Preservar selectedTemplate en ChecklistController
**Descripción**: Al re-renderizar el formulario de creación de checklist por errores de validación o DuplicateCodeException, se pierde el atributo `selectedTemplate` del modelo, lo que oculta el alert informativo y el sidebar. Se ha añadido el método `addSelectedTemplate()` para restaurarlo.

**Archivos**:
- `controller/ChecklistController.java` — método `addSelectedTemplate()` + llamado desde ambos paths de error

### R006 - Pantalla inicial con cards de listas de chequeo
**Descripción**: La pantalla de listado de checklists (`/checklists`) muestra cada checklist como una tarjeta (card) en lugar de una tabla. Cada card incluye:
- Código y estado (badge)
- Inspector y fecha
- Nombre de la plantilla base (si aplica)
- Contadores: número de cabeceras, fases e items de la lista

**Implementación**:
- Se añadieron campos `headerCount`, `phaseCount`, `itemCount` a `ChecklistDTO`
- `ChecklistService.toDTO()` calcula los contadores desde las colecciones ya cargadas (items y headerValues)
  - `itemCount = items.size()`
  - `headerCount = headerValues.size()`
  - `phaseCount = distinct phaseName no vacíos en items`
- La vista `checklist/list.html` reemplaza la tabla por un grid de cards (`row g-4` con `col-md-6 col-lg-4`)
- Se usan iconos FontAwesome para inspector, calendario y plantilla

**Archivos modificados**:
- `dto/ChecklistDTO.java` — +headerCount, phaseCount, itemCount con getters/setters
- `service/ChecklistService.java` — populate counts en toDTO()
- `templates/checklist/list.html` — tabla reemplazada por cards
