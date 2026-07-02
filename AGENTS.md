# Proyecto CHECKTRANS - Memoria de Agente

## Requisitos implementados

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
