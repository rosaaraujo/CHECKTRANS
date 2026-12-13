# CHECKTRANS - Roadmap

## Fases del Proyecto

### Fase 0 — Definición Arquitectónica (Completada)

**Objetivo:** Documentar la arquitectura completa del sistema antes de escribir código de negocio.

**Entregables:**
- `docs/AGENTS.md` — Guía para agentes IA
- `docs/architecture.md` — Documento de arquitectura
- `docs/roadmap.md` — Roadmap del proyecto
- `docs/domain-model.md` — Modelo de dominio conceptual

**Criterios de éxito:**
- Toda la documentación arquitectónica revisada y aprobada
- Stack tecnológico definido y congelado
- Convenciones de código establecidas
- Estrategia de testing definida

---

### Fase 1 — Proyecto Base + CRUD Listas de Chequeo (Completada)

**Objetivo:** Implementar el esqueleto del proyecto Spring Boot con CRUD completo de listas de chequeo.

**Entregables:**
- Proyecto Maven con Spring Boot 3.4, JPA, Thymeleaf, Bootstrap 5
- Modelo de dominio: `Checklist`, `ChecklistItem`, enums
- Repositorios JPA con métodos de búsqueda
- Servicio con lógica CRUD y mapeo DTO
- Controlador MVC con listado paginado, creación y detalle
- Vistas Thymeleaf: listado, formulario, detalle
- Manejo global de excepciones con vistas personalizadas
- Perfiles: `default` (PostgreSQL), `dev` (H2), `test` (H2)
- Dockerfile multi-etapa + docker-compose.yml
- Tests unitarios (dominio + servicio)
- Tests de integración (repositorio + controlador)
- 24 tests pasando

---

### Fase 2 — Preparación Calidad Técnica (Completada)

**Objetivo:** Configurar herramientas de calidad y ampliar cobertura de tests.

**Entregables:**
- JaCoCo 0.8.12 configurado con `prepare-agent` y `report`
- Surefire 3.5.2 configurado explícitamente
- Reporte de cobertura en `target/site/jacoco/index.html`
- Tests de config (`ChecktransPropertiesTest`)
- Tests de controladores (`HomeControllerTest`)
- Tests de DTOs (`ChecklistDTOTest`, `ChecklistCreateDTOTest`, `ChecklistItemDTOTest`)
- Tests de excepciones (`GlobalExceptionHandlerTest`, `ResourceNotFoundExceptionTest`, `DuplicateCodeExceptionTest`)
- 40 tests pasando, BUILD SUCCESS

---

### Fase 3 — Sistema Visual Corporativo (Completada)

**Objetivo:** Implementar un sistema visual corporativo con CSS modular, fragmentos Thymeleaf y demo UI.

**Funcionalidades:**
- Variables CSS con colores corporativos
- Navbar, footer y flash-messages como fragmentos Thymeleaf
- Página demo con todos los componentes UI
- Componentes: cards con gradiente, tablas corporativas, formularios, badges, empty-state
- Responsive design (mobile-first)

**Archivos creados/modificados:**
- `app.css` (reescrito) — Sistema de diseño CSS con variables y componentes
- `fragments/navbar.html`, `footer.html`, `flash-messages.html` — Fragmentos UI
- `fragments/layout.html` (actualizado) — Layout con fragmentos
- `index.html`, `checklist/*.html`, `error/*.html` — Vistas rediseñadas
- `DemoController.java`, `demo-ui.html` — Página demo
- Tests: `DemoControllerTest` + ajustes

**Cobertura de tests:** 45 tests, BUILD SUCCESS

---

### Fase 4 — Modelo JPA de Plantillas (Completada)

**Objetivo:** Implementar el modelo JPA completo para la gestión de plantillas con versionado y fases.

**Entregables:**
- `AuditableEntity` — Clase base `@MappedSuperclass` con id, createdAt, updatedAt
- `ChecklistTemplate` — Plantilla raíz con code único, name, description, active
- `ChecklistTemplateVersion` — Versión con versionNumber, status (ChecklistExecutionStatus), effectiveDate
- `ChecklistPhase` — Fase con phaseOrder, name, description
- `ChecklistItem` (template) — Item de definición con itemType (ItemType), required, options
- `ItemType` enum — YES_NO_NA, TEXT, NUMBER, DATE, TIME, SELECT, SIGNATURE, PHOTO, DOCUMENT
- `ChecklistExecutionStatus` enum — CREADA, VERIFICADA, COMPROBADA, ANULADA
- Repositorios JPA para cada entidad
- Tests de integración (14 tests)

**Cobertura de tests:** 58 tests (44 anteriores + 14 nuevos), BUILD SUCCESS

---

### Fase 5 — Gestión de Plantillas (CRUD servicios/vistas) (Completada)

**Objetivo:** Implementar servicios, DTOs, controladores y vistas para el CRUD de plantillas.

**Funcionalidades:**
- Servicio con lógica CRUD para plantillas, versiones, fases e ítems
- DTOs para crear/visualizar plantillas
- Controlador MVC con listado paginado, creación y detalle de plantillas
- Vistas Thymeleaf para gestión de plantillas
- Validación de datos de entrada
- Creación de una nueva versión en cada actualización

**Estado:** Completada

---

### Fase 6 — Versionado de Plantillas (Completada)

**Objetivo:** Conservar el historial de cambios de cada plantilla.

**Funcionalidades:**
- Versión inicial al crear la plantilla y una nueva en cada actualización
- Historial y detalle de versiones; solo la activa admite cambios

**Cobertura de tests:** 95 tests

---

### Fase 7 — Gestión de Fases (Completada)

**Objetivo:** Implementar gestión CRUD de fases dentro de versiones de plantilla, con reordenación.

**Funcionalidades:**
- CRUD completo de fases con código único dentro de cada versión
- Reordenación (moveUp/moveDown) intercambiando phaseOrder
- Vistas anidadas bajo `/templates/{templateId}/versions/{versionId}/phases`
- Validación de unicidad de código a nivel BD

**Cobertura de tests:** 109 tests (14 service + 10 controller nuevos), BUILD SUCCESS

---

### Fase 8 — Cabeceras, Documentos y Dashboard (En progreso)

**Objetivo:** Completar las listas con datos de cabecera, documentos y dashboard de KPIs.

**Hecho:**
- Cabeceras de plantilla y creación de listas desde plantilla, con elementos extra
- Relleno de los datos de cabecera (Fase B)

**Pendiente:**
- Firma digital mediante pad HTML5 Canvas, guardada como Base64
- **PDF**: documento profesional con logo corporativo, tabla de cabeceras, ítems codificados por color (SI=verde, NO=rojo, NA=gris), firma y sello, números de página, pie con versión y fecha
- **Excel (XLSX)**: mismo contenido estructurado con estilos, celdas coloreadas, anchos de columna y bordes
- Filtro por texto en el histórico, con acceso a PDF y Excel
- Dashboard: KPIs por estado, inspector y tipo de transporte, con filtros por fechas, estado e inspector

**Tecnologías previstas:** Apache POI (Excel), iText o Flying Saucer (PDF), Thymeleaf + Bootstrap 5 para el dashboard

---

### Fase 9 — Ejecución de Checklists (Completada)

**Objetivo:** Ejecutar una lista de chequeo y conservar el resultado.

**Funcionalidades:**
- Inicio desde una lista y reapertura de la ejecución en curso
- Cada ítem se califica como SI / NO / NA, con observaciones
- Resumen y confirmación antes de completar; los obligatorios se exigen
- Listado y consulta de ejecuciones completadas en modo solo lectura

---

### Fase 10 — API REST (Pendiente)

**Objetivo:** Exponer una API REST para integraciones con sistemas externos.

**Funcionalidades:**
- Endpoints REST para listas de chequeo
- Endpoints REST para ejecuciones
- Endpoints REST para plantillas
- Documentación OpenAPI/Swagger
- Autenticación con API Key o JWT

---

### Fase 11 — Notificaciones y Alertas (Pendiente)

**Objetivo:** Sistema de notificaciones para eventos del ciclo de vida de las listas.

**Funcionalidades:**
- Notificaciones in-app
- Alertas por email (SMTP)
- Webhooks para integraciones
- Suscripciones a eventos por usuario

---

### Fase 12 — Despliegue en Railway (Pendiente)

**Objetivo:** Desplegar la aplicación en Railway.app con CI/CD.

**Funcionalidades:**
- Pipeline CI/CD con Railway
- Variables de entorno para configuración
- Base de datos PostgreSQL gestionada por Railway
- Dominio personalizado
- SSL/TLS automático
- Backup de base de datos

---

### Fase 13 — Autenticación y Autorización (Pendiente)

**Objetivo:** Implementar seguridad con Spring Security y control de acceso basado en roles.

**Funcionalidades:**
- Registro y login de usuarios
- Roles: `ADMIN`, `INSPECTOR`, `VIEWER`
- Protección de rutas por rol
- Página de login personalizada con Thymeleaf
- Sesión y cierre de sesión
- Registro de auditoría (quién creó/modificó cada checklist)

**Modelo de dominio a implementar:**
- `User` — Usuario del sistema
- `Role` — Rol (enum)

---

## Fase B — Refactorización (Completada)

**Objetivo:** Corregir los fallos detectados y completar lo que quedó a medias antes de añadir funcionalidad nueva.

**Alcance:** Puntos B00-B31, detallados en `docs/fase B - refactorizacion.md`. Cada punto se realiza, se testea y se documenta por separado.

---

## Fase C — Cambios conceptuales y de diseño (Completada)

**Objetivo:** Revisar elementos, dependencias y visualización antes de retomar las fases pendientes: plantillas y listas editadas en una sola página, listas versionadas y ejecución por inspecciones.

**Alcance:** Puntos C01-C07, detallados en `docs/fase C - cambios conceptuales.md`. Cada punto se realiza, se testea y se documenta por separado.

---

## Fase D — API (D1 y D2 hechos)

`POST /api/templates` y `POST /api/checklists` (D1), y `POST /api/crearEjecucion` y `GET /api/verEjecucion` (D2), detallados en `docs/fase D - importacion JSON.md`.

## Resumen de Versiones

| Versión | Fases      | Funcionalidad Principal               | Tests |
|---------|------------|---------------------------------------|-------|
| 1.0.0   | Fase 1     | Proyecto base + CRUD listas           | 24    |
| 1.1.0   | Fase 2     | Calidad técnica (JaCoCo, cobertura)   | 40    |
| 1.2.0   | Fase 3     | Sistema visual corporativo            | 45    |
| 2.0.0   | Fase 4     | Modelo JPA de plantillas              | 58    |
| 2.1.0   | Fase 5     | Gestión de plantillas (CRUD)          | ~75   |
| 2.2.0   | Fase 6     | Versionado de plantillas              | 95    |
| 2.3.0   | Fase 7     | Gestión de fases                      | 109   |

Las fases siguientes aún no tienen versión publicada: la versión del proyecto es `2.0.0-SNAPSHOT`.

## Estado Actual

**Fase activa:** ninguna (Fase C completada)
**Próxima fase:** se retoman las fases pendientes
**Versión:** 2.0.0-SNAPSHOT
**Tests:** 186 tests, BUILD SUCCESS
