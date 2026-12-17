# CHECKTRANS - Guía para Agentes IA

## Resumen del Proyecto

Aplicación web corporativa para gestión de listas de chequeo de transportes.

**Stack:** Java 21, Spring Boot 3.4, Spring MVC, Thymeleaf, Bootstrap 5, JPA/Hibernate, PostgreSQL, Maven

## Estructura del Proyecto

```
checktrans/
├── pom.xml
├── mvnw / mvnw.cmd
├── Dockerfile
├── docker-compose.yml
├── .gitignore
├── docs/
│   ├── AGENTS.md
│   ├── arranque.md
│   ├── architecture.md
│   ├── domain-model.md
│   └── roadmap.md
├── README.md
├── src/
│   ├── main/
│   │   ├── java/es/araujo/checktrans/
│   │   │   ├── ChecktransApplication.java
│   │   │   ├── config/
│   │   │   │   └── ChecktransProperties.java
│   │   │   ├── controller/
│   │   │   │   ├── HomeController.java
│   │   │   │   ├── ChecklistController.java
│   │   │   │   ├── ChecklistTemplateController.java
│   │   │   │   └── DemoController.java
│   │   │   ├── domain/
│   │   │   │   ├── AuditableEntity.java
│   │   │   │   ├── Checklist.java
│   │   │   │   ├── ChecklistItem.java
│   │   │   │   ├── ChecklistVersion.java
│   │   │   │   ├── ChecklistListPhase.java
│   │   │   │   ├── enums/
│   │   │   │   │   ├── ChecklistStatus.java
│   │   │   │   │   ├── TransportType.java
│   │   │   │   │   ├── ItemType.java
│   │   │   │   │   └── ChecklistExecutionStatus.java
│   │   │   │   └── template/
│   │   │   │       ├── ChecklistTemplate.java
│   │   │   │       ├── ChecklistTemplateVersion.java
│   │   │   │       ├── ChecklistPhase.java
│   │   │   │       └── ChecklistItem.java
│   │   │   ├── dto/
│   │   │   │   ├── ChecklistDTO.java
│   │   │   │   ├── ChecklistCreateDTO.java
│   │   │   │   ├── ChecklistHeaderSaveDTO.java
│   │   │   │   ├── ChecklistItemDTO.java
│   │   │   │   ├── ChecklistPhaseCreateDTO.java
│   │   │   │   ├── ChecklistTemplateDTO.java
│   │   │   │   ├── ChecklistTemplateCreateDTO.java
│   │   │   │   └── ChecklistTemplateVersionDTO.java
│   │   │   ├── exception/
│   │   │   │   ├── ResourceNotFoundException.java
│   │   │   │   ├── DuplicateCodeException.java
│   │   │   │   ├── ChecklistInUseException.java
│   │   │   │   ├── ExecutionClosedException.java
│   │   │   │   ├── RequiredItemsPendingException.java
│   │   │   │   ├── InvalidStatusTransitionException.java
│   │   │   │   ├── TemplateContentException.java
│   │   │   │   ├── ConcurrentTemplateChangeException.java
│   │   │   │   ├── HeaderValueRejectedException.java
│   │   │   │   └── GlobalExceptionHandler.java
│   │   │   ├── repository/
│   │   │   │   ├── ChecklistRepository.java
│   │   │   │   └── template/
│   │   │   │       ├── ChecklistTemplateRepository.java
│   │   │   │       ├── ChecklistTemplateVersionRepository.java
│   │   │   │       ├── ChecklistPhaseRepository.java
│   │   │   │       └── ChecklistTemplateItemRepository.java
│   │   │   ├── service/
│   │   │   │   ├── ChecklistService.java
│   │   │   │   └── ChecklistTemplateService.java
│   │   │   ├── mapper/
│   │   │   │   └── package-info.java
│   │   │   ├── audit/
│   │   │   │   └── package-info.java
│   │   │   ├── util/
│   │   │   │   └── package-info.java
│   │   │   └── model/
│   │   │       └── package-info.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── ValidationMessages.properties
│   │       ├── checktrans.yml
│   │       ├── static/
│   │       │   ├── css/app.css
│   │       │   └── js/
│   │       │       ├── app.js
│   │       │       ├── checklist-form.js
│   │       │       └── template-editor.js
│   │       └── templates/
│   │           ├── error/
│   │           │   ├── 400.html
│   │           │   ├── 404.html
│   │           │   ├── 405.html
│   │           │   ├── 409.html
│   │           │   └── 500.html
│   │           ├── fragments/
│   │           │   ├── layout.html
│   │           │   ├── template-editor.html
│   │           │   └── template-content.html
│   │           ├── checklist/
│   │           │   ├── list.html
│   │           │   ├── form.html
│   │           │   └── detail.html
│   │           └── template/
│   │               ├── list.html
│   │               ├── form.html
│   │               ├── detail.html
│   │               ├── versions.html
│   │               └── version-detail.html
│   └── test/
│       ├── java/es/araujo/checktrans/
│       │   ├── ChecktransApplicationTests.java
│       │   ├── config/
│       │   │   └── ChecktransPropertiesTest.java
│   │       ├── controller/
│   │       │   ├── ChecklistControllerTest.java
│   │       │   ├── ChecklistTemplateControllerTest.java
│   │       │   ├── DemoControllerTest.java
│   │       │   └── HomeControllerTest.java
│       │   ├── domain/
│       │   │   ├── ChecklistTest.java
│       │   │   └── ChecklistItemTest.java
│       │   ├── dto/
│       │   │   ├── ChecklistDTOTest.java
│       │   │   ├── ChecklistCreateDTOTest.java
│       │   │   └── ChecklistItemDTOTest.java
│       │   ├── exception/
│       │   │   ├── DuplicateCodeExceptionTest.java
│       │   │   ├── GlobalExceptionHandlerTest.java
│       │   │   └── ResourceNotFoundExceptionTest.java
│       │   ├── repository/
│       │   │   ├── ChecklistRepositoryTest.java
│       │   │   └── template/
│       │   │       └── ChecklistTemplateRepositoryTest.java
│   │       └── service/
│   │           ├── ChecklistServiceTest.java
│   │           └── ChecklistTemplateServiceTest.java
│       └── resources/
│           └── application.yml
```

## Paquetes

Todos los paquetes Java bajo `es.araujo.checktrans`.

## Convenciones

- **Controladores**: Spring MVC `@Controller`, nombres en plural (ChecklistController)
- **Servicios**: `@Service` con `@Transactional`
- **Repositorios**: Spring Data JPA `@Repository`
- **DTOs**: clases planas con getters/setters, sin Lombok
- **Validación**: `jakarta.validation` con anotaciones
- **Vistas**: Thymeleaf con `layout:decorate`, carpetas por recurso
- **Tests**: JUnit 5 + Mockito + MockMvc + @DataJpaTest + @WebMvcTest + @SpringBootTest
- **Cobertura**: JaCoCo 0.8.12, reporte en `target/site/jacoco/index.html`
- **Logging**: SLF4J + Logback (via Spring Boot starter)
- **Configuración**: YAML exclusivamente

## Perfiles

| Perfil   | Base de datos         | DDL  | SQL Show | Thymeleaf Cache |
|----------|----------------------|------|----------|-----------------|
| default  | PostgreSQL (5432)    | validate | false | true          |
| dev      | H2 (memoria)         | create-drop | true | false        |
| test     | H2 (memoria)         | create-drop | false | n/a         |

El esquema de PostgreSQL lo crea y actualiza Flyway con los scripts de `src/main/resources/db/migration` (desactivado en `dev` y `test`). Cada cambio en una entidad necesita un script nuevo (`V2__...`); uno ya aplicado no se modifica.

## Comandos

```bash
# Desarrollo local
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Tests (con cobertura JaCoCo)
./mvnw test

# Tests sin cobertura (más rápido)
./mvnw surefire:test

# Reporte de cobertura
# Se genera automáticamente en target/site/jacoco/index.html tras ./mvnw test

# Package
./mvnw package -DskipTests

# Docker
docker compose up --build
```

## Documentación

| Documento                | Descripción                                      |
|--------------------------|--------------------------------------------------|
| `docs/architecture.md`   | Arquitectura completa del sistema                |
| `docs/domain-model.md`   | Modelo de dominio conceptual                     |
| `docs/roadmap.md`        | Roadmap completo con todas las fases             |
| `docs/AGENTS.md`         | Guía para agentes IA                             |
| `docs/fase B - refactorizacion.md` | Puntos y seguimiento de la Fase B      |
| `docs/fase C - cambios conceptuales.md` | Puntos y seguimiento de la Fase C |

## Fases del Proyecto

| Fase | Estado       | Descripción                                     |
|------|-------------|-------------------------------------------------|
| 0    | Completada  | Definición arquitectónica y documentación       |
| 1    | Completada  | Proyecto base + CRUD listas de chequeo          |
| 2    | Completada  | Preparación calidad técnica (JaCoCo, Surefire, tests) |
| 3    | Completada  | Sistema visual corporativo                      |
| 4    | Completada  | Modelo JPA de plantillas (templates)            |
| 5    | Completada  | Gestión de plantillas (CRUD servicios/vistas)   |
| 6    | Completada  | Versionado de plantillas                        |
| 7    | Completada  | Gestión de fases                                |
| 8    | En progreso | Cabeceras y creación desde plantilla (hecho); firma, PDF, Excel, histórico filtrado y dashboard (pendiente) |
| 9    | Completada  | Ejecución de Checklists (workflow: start, save, complete, vistas) |
| 10   | Pendiente   | API REST                                        |
| 11   | Pendiente   | Notificaciones y alertas                        |
| 12   | Pendiente   | Despliegue en Railway                           |
| 13   | Pendiente   | Autenticación y autorización                    |
| B    | Completada  | Refactorización: fallos y funcionalidad a medias (`docs/fase B - refactorizacion.md`) |
| C    | En progreso | Cambios conceptuales y de diseño (`docs/fase C - cambios conceptuales.md`) |

## Funcionalidades Principales (Completadas)

### 1. Gestión de Plantillas (CRUD)
- Alta, edición y consulta de la plantilla completa en una sola página (Fase C, C01): datos, cabeceras y fases con sus items
- Filas editables: añadir, eliminar y reordenar, con un único Guardar; se puede desactivar
- Cabeceras de tipo texto, número, fecha o selección; items SI-NO-NA o lista de opciones separadas por guiones

### 2. Sistema de Versionado de Plantillas
- Versión inicial (v1) al crear la plantilla y una nueva en cada guardado con cambios, marcada como activa
- Cada versión tiene sus cabeceras, fases e items; las anteriores se consultan en solo lectura
- Estados: CREADA, VERIFICADA, COMPROBADA, ANULADA

### 3. Edición simultánea y validación
- Si la plantilla se guardó mientras se editaba, se rechaza el guardado
- Códigos únicos: cabeceras y fases en la versión; items en su fase

### 4. Listas de Chequeo
- Creación (manual o desde plantilla), consulta, cambio de estado y eliminación
- Datos de cabecera que se rellenan en el detalle mientras la lista está en borrador
- Listado paginado con búsqueda por inspector
- Estados: DRAFT → COMPLETED → APPROVED o REJECTED

### 5. Sistema Visual Corporativo
- Paleta corporativa: azul marino oscuro (#1e3c78) como color primario
- Navbar, footer y mensajes flash como fragmentos Thymeleaf reutilizables
- Layout maestro (`layout.html`) con `layout:decorate`
- Componentes: cards con gradiente, tablas corporativas, badges, empty-state
- Diseño responsivo (mobile-first) con Bootstrap 5
- Página demo con todos los componentes UI

### 6. Ejecución de Checklists (Workflow)
- Se inicia desde una lista y reabre la ejecución en curso si existe
- Cada ítem se valora como SI, NO o NA, con observaciones por ítem, fase y general
- Los ítems obligatorios se exigen al completar; una ejecución completada no se modifica
- Listado paginado y consulta en modo solo lectura

## Funcionalidades Pendientes (Próximas Fases)

Detalle y tareas en `docs/roadmap.md`, en este orden:

- **Fase E**: autenticación y autorización (E1-E6)
- **Fase F**: cambios de diseño (F1-F4)
- **Fase G**: despliegue en OVH con Easypanel (G1-G5)
- **Fase H**: informes y dashboard (H1-H5)
- **Fase I**: resto de la API (I1-I5), completada
- **Fase J**: notificaciones y alertas (J1-J4)
- **Fase K**: nuevos tipos de items y cabeceras (K1-K5)

## Diseño de UI (Implementado)
- Server-side rendering con Thymeleaf, sin frameworks SPA
- Layout maestro (`fragments/layout.html`) con navbar, footer y mensajes flash
- Bootstrap 5 como base con personalización extensa en `css/app.css`
- Paleta de colores corporativa: azul marino oscuro (#1e3c78) como color primario
- Codificación por color: verde para SI, rojo para NO, gris para NA
- Diseño responsivo: las tablas colapsan a layout tipo card en móviles (<768px)
- Micro-interacciones: sombras, escalas en hover, animación fadeInUp en tarjetas

## Fase Actual

Fase E en curso: E1 (usuarios y roles), E2 (login), E3 (permisos), E4 (clave de la API), E5 (inspector conectado) y E6 (autoría) hechos; `docs/fase E - autenticacion.md`.
**Después**: resto de la Fase E y Fases F a K

## Archivos Creados en Fase 4

Las tablas de archivos por fase son históricas. La Fase C (C01) eliminó los controladores, servicios, DTOs de lectura y vistas separadas de cabeceras, fases e items.

| Archivo | Propósito |
|---------|-----------|
| `src/main/java/.../domain/enums/ItemType.java` | Enum con 9 tipos de ítem (YES_NO_NA, TEXT, NUMBER, DATE, TIME, SELECT, SIGNATURE, PHOTO, DOCUMENT) |
| `src/main/java/.../domain/enums/ChecklistExecutionStatus.java` | Enum con estados de versión (CREADA, VERIFICADA, COMPROBADA, ANULADA) |
| `src/main/java/.../domain/AuditableEntity.java` | Clase base abstracta `@MappedSuperclass` con id, createdAt, updatedAt y callbacks @PrePersist/@PreUpdate |
| `src/main/java/.../domain/template/ChecklistTemplate.java` | Entidad raíz de plantilla con code único, name, description, active, y OneToMany a versiones |
| `src/main/java/.../domain/template/ChecklistTemplateVersion.java` | Versión de plantilla con versionNumber, status, effectiveDate, y OneToMany a fases |
| `src/main/java/.../domain/template/ChecklistPhase.java` | Fase/grupo dentro de una versión con phaseOrder, name, description, y OneToMany a ítems |
| `src/main/java/.../domain/template/ChecklistItem.java` | Ítem de definición con itemOrder, description, itemType (enum), required, options (para SELECT) |
| `src/main/java/.../repository/template/ChecklistTemplateRepository.java` | Repositorio con findByCode, findByActiveTrue, existsByCode |
| `src/main/java/.../repository/template/ChecklistTemplateVersionRepository.java` | Repositorio con findByTemplateIdOrderByVersionNumberDesc, findTopByTemplateIdOrderByVersionNumberDesc, findFirstByTemplateIdAndActiveVersionTrue |
| `src/main/java/.../repository/template/ChecklistPhaseRepository.java` | Repositorio con findByVersionIdOrderByPhaseOrderAsc |
| `src/main/java/.../repository/template/ChecklistTemplateItemRepository.java` | Repositorio con findByPhaseIdOrderByItemOrderAsc |
| `src/test/java/.../repository/template/ChecklistTemplateRepositoryTest.java` | 14 tests de integración JPA: CRUD, relaciones, cascada, tipos de ítem, transición de estados |

## Archivos Creados en Fase 7

| Archivo | Propósito |
|---------|-----------|
| `src/main/java/.../dto/ChecklistPhaseDTO.java` | DTO de fase con id, versionId, code, phaseOrder, name, description, createdAt, updatedAt |
| `src/main/java/.../dto/ChecklistPhaseCreateDTO.java` | DTO de creación/edición con Bean Validation (@NotBlank, @NotNull, @Size) |
| `src/main/java/.../service/ChecklistPhaseService.java` | Servicio CRUD + reorder: create vía cascada desde versión, update directo, delete vía orphanRemoval, moveUp/moveDown intercambiando phaseOrder |
| `src/main/java/.../controller/ChecklistPhaseController.java` | MVC controller anidado bajo /templates/{templateId}/versions/{versionId}/phases con endpoints list, create, edit, update, delete, moveUp, moveDown |
| `src/main/resources/templates/phase/list.html` | Vista de listado con tabla responsive, botones de reordenación (up/down), editar y eliminar por fase |
| `src/main/resources/templates/phase/form.html` | Vista de formulario con campos orden, código, nombre, descripción y validación |
| `src/test/java/.../service/ChecklistPhaseServiceTest.java` | 14 tests unitarios: CRUD, duplicado, reordenación (moveUp, moveDown, límites) |
| `src/test/java/.../controller/ChecklistPhaseControllerTest.java` | 10 tests MVC: list, create form, create validation errors, create success, edit form, update, update validation errors, delete, moveUp, moveDown |

## Archivos Creados en Fase 6

| Archivo | Propósito |
|---------|-----------|
| `src/main/java/.../dto/ChecklistTemplateVersionDTO.java` | DTO de versión con id, templateId, templateCode, templateName, versionNumber, activeVersion, status, publicationDate, effectiveDate, createdAt, updatedAt |
| `src/main/resources/templates/template/versions.html` | Vista de historial de versiones con tabla responsive, badges de estado (CREADA/VERIFICADA/COMPROBADA/ANULADA), columna activa, paginación implícita |
| `src/main/resources/templates/template/version-detail.html` | Vista de detalle de versión con número, estado, activa, fechas de publicación y efectividad |

## Archivos Creados en Fase 5

| Archivo | Propósito |
|---------|-----------|
| `src/main/java/.../dto/ChecklistTemplateDTO.java` | DTO de vista con id, code, name, description, active, createdAt, updatedAt |
| `src/main/java/.../dto/ChecklistTemplateCreateDTO.java` | DTO para crear/editar con Bean Validation (@NotBlank, @Size) y message keys |
| `src/main/java/.../service/ChecklistTemplateService.java` | Servicio CRUD + soft deactivate con findAll (Pageable), findById, create, update, deactivate, searchByName |
| `src/main/java/.../controller/ChecklistTemplateController.java` | MVC controller con endpoints GET /templates (lista paginada + búsqueda), GET/POST /templates/new, GET/POST /templates/{id}/edit, POST /templates/{id}/deactivate |
| `src/main/resources/ValidationMessages.properties` | Mensajes de validación en español para las anotaciones de los DTOs |
| `src/main/resources/templates/template/list.html` | Vista de listado con paginación, búsqueda por nombre, tabla responsive, estado activo/inactivo con badges |
| `src/main/resources/templates/template/form.html` | Vista de formulario con validación cliente (HTML5) + servidor (Thymeleaf errors) |
| `src/main/resources/templates/template/detail.html` | Vista de detalle con info general, fechas de creación/actualización, acciones de editar/desactivar |
| `src/test/java/.../controller/ChecklistTemplateControllerTest.java` | 9 tests MVC con MockMvc: list, create form, create success, validation errors, detail, edit form, update, update validation errors, deactivate |
| `src/test/java/.../service/ChecklistTemplateServiceTest.java` | 11 tests unitarios con Mockito: create, duplicate code on create, findById, not found, update, duplicate code on update, update same code, deactivate, deactivate not found, pagination, searchByName |

## Modificaciones en Fase 7

| Archivo | Cambio |
|---------|--------|
| `src/main/java/.../domain/template/ChecklistPhase.java` | Añadido campo `code` (String, length=20) y `@UniqueConstraint(columnNames = {"version_id", "code"})` a nivel de tabla |
| `src/main/java/.../repository/template/ChecklistPhaseRepository.java` | Añadidos findByVersionIdAndId, existsByVersionIdAndCode, findTopByVersionIdOrderByPhaseOrderDesc |
| `src/main/resources/templates/template/version-detail.html` | Añadido botón "Gestionar Fases" en la tarjeta de acciones |
| `src/main/resources/ValidationMessages.properties` | Añadidas 6 claves de mensaje para validación de fase (code, order, name, description) |
| `src/test/java/.../repository/template/ChecklistTemplateRepositoryTest.java` | Actualizados tests de fase para incluir campo `code` |

## Modificaciones en Fase 6

| Archivo | Cambio |
|---------|--------|
| `src/main/java/.../domain/template/ChecklistTemplateVersion.java` | Se añadieron campos `activeVersion` (Boolean) y `publicationDate` (LocalDate) |
| `src/main/java/.../dto/ChecklistTemplateDTO.java` | Se añadieron campos `currentVersionNumber` (Integer) y `currentVersionDate` (LocalDate) |
| `src/main/java/.../service/ChecklistTemplateService.java` | `create()` ahora crea versión inicial (v1, activa, fecha actual); `update()` crea nueva versión (versionNumber+1), la marca activa y desactiva las anteriores; nuevos métodos `findVersionsByTemplateId()` y `findVersionById()` |
| `src/main/java/.../controller/ChecklistTemplateController.java` | Nuevos endpoints `GET /{id}/versions` (historial) y `GET /{id}/versions/{versionId}` (detalle versión) |
| `src/main/resources/templates/template/detail.html` | Añadida sección "Versión Actual" con número y fecha; botón "Historial de Versiones" |
| `src/main/resources/templates/template/list.html` | Añadida columna "Versión" con badge v{N} |
| `src/test/java/.../service/ChecklistTemplateServiceTest.java` | 16 tests: actualizados create/update para verificar creación de versiones; nuevos tests: findVersionsByTemplateId, findVersionById, version mismatch |
| `src/test/java/.../controller/ChecklistTemplateControllerTest.java` | 11 tests: nuevos tests para version history y version detail endpoints |
| `src/test/java/.../repository/template/ChecklistTemplateRepositoryTest.java` | Actualizados todos los tests de versión para incluir activeVersion y publicationDate |

## Archivos Creados en Fase 8-B

| Archivo | Propósito |
|---------|-----------|
| `src/main/java/.../domain/enums/ChecklistHeaderType.java` | Enum TEXT, NUMBER, DATE, SELECT para tipos de cabecera de plantilla |
| `src/main/java/.../domain/template/ChecklistTemplateHeader.java` | Entidad cabecera de plantilla con code, label, headerOrder, headerType, options, required y @ManyToOne->ChecklistTemplate |
| `src/main/java/.../domain/ChecklistHeaderValue.java` | Entidad valor de cabecera en ejecución (headerId, headerCode, headerLabel, headerType, value, headerOrder) |
| `src/main/java/.../dto/ChecklistTemplateHeaderDTO.java` | DTO de lectura para cabeceras de plantilla |
| `src/main/java/.../dto/ChecklistTemplateHeaderCreateDTO.java` | DTO de creación/edición con Bean Validation |
| `src/main/java/.../dto/ChecklistHeaderValueDTO.java` | DTO para valores de cabecera en ejecución |
| `src/main/java/.../dto/PhaseGroupDTO.java` | DTO para agrupar items por fase (phaseOrder, phaseName, items) |
| `src/main/java/.../repository/template/ChecklistTemplateHeaderRepository.java` | Repositorio con findByTemplateIdOrderByHeaderOrderAsc, findByTemplateIdAndId, existsByTemplateIdAndCode, deleteByTemplateId |
| `src/main/java/.../repository/ChecklistHeaderValueRepository.java` | Repositorio para ChecklistHeaderValue |
| `src/main/java/.../service/ChecklistTemplateHeaderService.java` | Servicio CRUD con DuplicateCodeException / ResourceNotFoundException |
| `src/main/java/.../controller/ChecklistTemplateHeaderController.java` | MVC controller bajo /templates/{templateId}/headers (list, create, edit, update, delete) |
| `src/main/resources/templates/header/list.html` | Vista listado de cabeceras con tabla + empty state |
| `src/main/resources/templates/header/form.html` | Vista formulario con toggle SELECT para tipo, textarea de opciones |

## Modificaciones en Fase 8-B

| Archivo | Cambio |
|---------|--------|
| `src/main/java/.../domain/template/ChecklistTemplate.java` | Añadido `@OneToMany` headers + helpers addHeader/removeHeader |
| `src/main/java/.../domain/Checklist.java` | Añadidos templateId (nullable) y templateName |
| `src/main/java/.../domain/ChecklistItem.java` | Añadidos phaseOrder, phaseName, code, itemType, required |
| `src/main/java/.../dto/ChecklistTemplateDTO.java` | Añadido currentVersionId |
| `src/main/java/.../dto/ChecklistDTO.java` | Añadidos templateId, templateName, headerValues, nuevos campos de item |
| `src/main/java/.../dto/ChecklistCreateDTO.java` | Añadido templateId |
| `src/main/java/.../dto/ChecklistItemDTO.java` | Añadidos code, itemType, required, phaseOrder, phaseName |
| `src/main/java/.../service/ChecklistTemplateService.java` | toDTO() ahora setea currentVersionId |
| `src/main/java/.../service/ChecklistService.java` | Nuevos 3 deps (template, version, header repos); create() copia items/headers desde template activa y permite items manuales (phaseOrder=0); se cambió `else if` por `if` para permitir items manuales + template |
| `src/main/java/.../controller/ChecklistController.java` | Añadido ChecklistTemplateService dep; nuevo endpoint /from-template/{templateId}; detail() agrupa items por fase en PhaseGroupDTO |
| `src/main/resources/ValidationMessages.properties` | Añadidos mensajes para cabeceras |
| `src/main/resources/templates/checklist/form.html` | Añadido selector de plantilla; items manuales siempre visibles; info alert cuando hay plantilla; **eliminados matrícula y tipo de transporte** |
| `src/main/resources/templates/checklist/detail.html` | **Eliminados matrícula y tipo de transporte** del detalle; items agrupados por fase |
| `src/main/resources/templates/checklist/list.html` | **Eliminadas columnas matrícula y tipo de transporte** del listado |
| `src/main/java/.../domain/Checklist.java` | **Eliminados campos transportPlate y transportType** (se definen como cabeceras de plantilla si se necesitan) |
| `src/main/java/.../dto/ChecklistDTO.java` | **Eliminados transportPlate y transportType** |
| `src/main/java/.../dto/ChecklistCreateDTO.java` | **Eliminados transportPlate y transportType** y sus validaciones |
| `src/main/java/.../service/ChecklistService.java` | **Eliminado searchByPlate** y referencias a transportPlate/transportType en create() y toDTO() |
| `src/main/java/.../repository/ChecklistRepository.java` | **Eliminados findByTransportPlateContainingIgnoreCase** |
| `src/main/java/.../controller/ChecklistController.java` | detail() agrupa items por fase en PhaseGroupDTO |
| `src/main/resources/templates/checklist/detail.html` | Muestra template name/link, header values, items agrupados por fase con PhaseGroupDTO |
| `src/main/resources/templates/template/detail.html` | Botones "Gestionar Cabeceras", "Gestionar Fases" directo, "Crear Lista desde Plantilla" |
| `src/main/resources/templates/template/list.html` | Botón "Crear Lista" por fila |
| `src/main/resources/templates/fragments/navbar.html` | Añadido enlace "Plantillas" |

## Archivos Creados en Fase 9

| Archivo | Propósito |
|---------|-----------|
| `src/main/java/.../domain/enums/ExecutionStatus.java` | Enum con estados IN_PROGRESS, COMPLETED para ejecuciones |
| `src/main/java/.../domain/ChecklistExecution.java` | Entidad raíz de ejecución con checklist, startDateTime, endDateTime, observations, status y OneToMany a fases |
| `src/main/java/.../domain/ChecklistExecutionPhase.java` | Fase de ejecución con code, name, phaseOrder, observations y OneToMany a items |
| `src/main/java/.../domain/ChecklistExecutionItem.java` | Ítem de ejecución con code, description, itemOrder, value (SI/NO/NA) y observations |
| `src/main/java/.../dto/ChecklistExecutionDTO.java` | DTO de ejecución con checklistCode, checklistInspectorName, fases con items |
| `src/main/java/.../dto/ChecklistExecutionPhaseDTO.java` | DTO de fase de ejecución con code, name, phaseOrder, observations, items |
| `src/main/java/.../dto/ChecklistExecutionItemDTO.java` | DTO de ítem de ejecución con code, description, value, observations |
| `src/main/java/.../dto/ExecutionSaveDTO.java` | DTO de formulario con observations generales y mapas por id: `items` (value, observations) y `phaseObservations` (Fase B, B03) |
| `src/main/java/.../repository/ChecklistExecutionRepository.java` | Repositorio con findAllByOrderByCreatedAtDesc, findTopByChecklistIdOrderByCreatedAtDesc, existsByChecklistId |
| `src/main/java/.../repository/ChecklistExecutionPhaseRepository.java` | Repositorio con findByExecutionIdOrderByPhaseOrderAsc |
| `src/main/java/.../repository/ChecklistExecutionItemRepository.java` | Repositorio con findByExecutionPhaseIdOrderByItemOrderAsc |
| `src/main/java/.../service/ChecklistExecutionService.java` | Servicio con startExecution (crea desde checklist copiando fases/items), findById, findAll, saveItems, complete |
| `src/main/java/.../controller/ChecklistExecutionController.java` | MVC controller con endpoints GET /executions (list), GET /executions/{id} (execute/detail según status), POST /executions/start/{checklistId} (reabre la ejecución en curso si existe), POST /executions/{id}/save, POST /executions/{id}/complete |
| `src/main/resources/templates/execution/list.html` | Vista de listado con tabla responsive, paginación, badges de estado |
| `src/main/resources/templates/execution/execute.html` | Vista de ejecución con botones SI/NO/NA, observaciones por item/fase/general, resumen en vivo, guardar/completar |
| `src/main/resources/templates/execution/detail.html` | Vista de detalle read-only con resultados coloreados, resumen, enlace a checklist |
| `src/test/java/.../service/ChecklistExecutionServiceTest.java` | 7 tests unitarios: start, checklist not found, findById, not found, pagination, complete, saveItems |
| `src/test/java/.../controller/ChecklistExecutionControllerTest.java` | 6 tests MVC: list, execute page, detail page, start redirect, save redirect, complete redirect |

## Modificaciones en Fase 9

| Archivo | Cambio |
|---------|--------|
| `src/main/resources/templates/fragments/navbar.html` | Añadido enlace "Ejecuciones" en la barra de navegación |
| `src/main/resources/templates/checklist/detail.html` | Añadido botón "Ejecutar Lista" en la columna de acciones |
| `src/main/resources/ValidationMessages.properties` | Añadido mensaje execution.observations.max |
| `docs/AGENTS.md` | Actualizada tabla de fases, estado actual, archivos creados y modificaciones |

## Notas Técnicas

### JPA y Hibernate
- `AuditableEntity` es `@MappedSuperclass` usada por todas las entidades de template. No debe anotarse con `@Entity`.
- `domain.template.ChecklistItem` usa `@Entity(name = "ChecklistTemplateItem")` para evitar colisión con `domain.ChecklistItem` (mismo nombre simple).
- Los repositorios de template usan nombres únicos (`ChecklistTemplateItemRepository`) para evitar colisión de beans con `repository.ChecklistItemRepository`.
- Las relaciones en cascada se construyen con los métodos helper `addVersion()`, `addPhase()`, `addItem()` en las entidades padre, que establecen la referencia bidireccional. Para cascade delete correcto, guardar solo la raíz del grafo (templateRepository.save), no los hijos individualmente.

### Entidades (4 nuevas + 2 enums + 1 base)
```
ChecklistTemplate (1) ─── * ChecklistTemplateVersion (1) ─── * ChecklistPhase (1) ─── * ChecklistItem
```

### Tests
- **Totales**: 186, BUILD SUCCESS (Fase D, D2).
- Fase 4: 14 tests de integración cubren CRUD por código, activos, versiones, fases, ítems, cascade delete, variantes de ItemType, transición de ChecklistExecutionStatus.
- Fase 5: 11 tests unitarios de servicio (Mockito) + 9 tests MVC (MockMvc) cubren CRUD completo, validación, búsqueda, soft delete.
- Fase 6: 5 nuevos tests unitarios de servicio (findVersionsByTemplateId, findVersionById, version mismatch, error cases) + 2 nuevos tests MVC (version history, version detail). 16 tests de servicio total + 11 tests MVC total.
- Fase 7: 14 tests unitarios de servicio (CRUD, duplicado, reordenación, límites) + 10 tests MVC (list, create/edit/delete, validación, moveUp/moveDown).

### Editor de plantillas (Fase C, C01)
- `ChecklistTemplateService` recibe la plantilla entera (`ChecklistTemplateCreateDTO`), la valida y crea una versión; el orden es la posición en el formulario.
- `static/js/template-editor.js` renumera los nombres de los campos (`phases[0].items[1].code`) al añadir, mover o eliminar filas.
- `TemplateContentException` lleva los errores por campo; el formulario los pinta junto a cada uno.

### Ejecuciones por API (Fase D, D2)
- `POST /api/crearEjecucion` y `GET /api/verEjecucion?id=`.
- Una lista puede tener varias ejecuciones en curso; `reopen` ya no lo impide.

### Crear desde JSON (Fase D, D1)
- `POST /api/templates` y `POST /api/checklists`; solo crean y no piden autenticación.
- Detalle en `fase D - importacion JSON.md`; ejemplos en `ejemplos/`.

### Elementos en las fases (Fase C, C07)
- Las fases de plantilla, lista e inspección tienen `elements` (JSON, `V6`) con sus características.
- Editor: `element-card` y `characteristic-row`; inspección: `fragments/element-unit.html` y `execution.js`.
- En las plantillas Thymeleaf, `__texto__` es preprocesado: no usarlo como marcador.

### Tipos de item (Fase C, C06)
- SI-NO-NA, lista de opciones, texto, número y fecha.

### Edición de listas (Fase C, C05)
- `/checklists/{id}/edit` usa `fragments/editor-sections.html` y `template-editor.js`, comunes con las plantillas; `ContentRules` valida ambos.
- `ChecklistService.update` crea una versión por guardado con cambios; `/checklists/{id}/versions` es de solo lectura.
- No quedan elementos adicionales ni observaciones en los items de lista (`V5`).

### Visualización (Fase C, C04)
- `/executions` filtra por `inspector` y `status`; la lista y su detalle muestran sus ejecuciones.

### Ejecución por inspecciones (Fase C, C03)
- `ChecklistExecution` fija la versión de lista; cada `ChecklistExecutionPhase` es una inspección (I-00 cabeceras, I-01... fases) con inspector, fecha y `completedAt`.
- La actual es la primera sin completar; solo se reabre la última completada y nunca tras aprobar o rechazar.
- La lista ya no tiene inspector, fecha, observaciones ni estado; `ChecklistStatus` no existe.
- Las secciones anteriores que describen estados de lista y la pantalla `execute.html` son históricas.

### Estructura de las listas (Fase C, C02)
- `Checklist` tiene nombre y versiones (`ChecklistVersion`); cada versión, sus cabeceras y fases (`ChecklistListPhase`) con items.
- `Checklist.getPhases()` y `getHeaderValues()` devuelven los de la última versión.
- La versión 1 copia la versión activa de la plantilla; las tablas de archivos por fase de más arriba no reflejan estos cambios.

### Versionado de Plantillas (Fase 6)
- `ChecklistTemplate.create()` crea automáticamente la versión inicial (v1) con `activeVersion=true` y `publicationDate=LocalDate.now()`.
- `ChecklistTemplateService.update()` solo crea versión si hay cambios: la construye desde el formulario y marca las demás como inactivas.
- Las versiones se almacenan en la relación `@OneToMany` dentro de `ChecklistTemplate` y se persisten en cascada.
- La columna `active_version` en `checklist_template_versions` permite identificar rápidamente la versión activa de una plantilla.
- `ChecklistTemplateDTO` incluye `currentVersionNumber` y `currentVersionDate` para mostrar en listados y detalle.
- Versión detalle muestra: número de versión, estado, activa/inactiva, fecha de publicación, fecha de efectividad, timestamps de auditoría.

### JaCoCo
- Configurado con `prepare-agent` (pre-test) y `report` (post-test, fase `test`). Reporte HTML en `target/site/jacoco/index.html`. El argumento del agente se pasa a Surefire vía `<argLine>${jacoco.agent.argLine}</argLine>`.

### Surefire
- Configurado con includes `**/*Test.java` y `**/*Tests.java`, excludes `**/Abstract*.java`.

### PowerShell / Windows
- El repackage de Spring Boot falla en Windows si el `.jar` está bloqueado por otro proceso. Solución: limpiar `target/` o usar `.\mvnw.cmd clean test`.
- Para pasar `-D` args con puntos: `.\mvnw.cmd package '-Dspring-boot.repackage.skip=true'`.
