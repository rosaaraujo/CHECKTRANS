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

### Fase 8 — Cabeceras de plantilla (Completada en parte)

- Cabeceras de plantilla, creación de listas desde plantilla y relleno de cabeceras (Fase B)
- Lo que quedaba pendiente (firma, PDF, Excel, filtro y dashboard) pasa a las Fases K (firma) y H (el resto)

---

### Fase 9 — Ejecución de Checklists (Completada)

**Objetivo:** Ejecutar una lista de chequeo y conservar el resultado.

**Funcionalidades:**
- Inicio desde una lista y reapertura de la ejecución en curso
- Cada ítem se califica como SI / NO / NA, con observaciones
- Resumen y confirmación antes de completar; los obligatorios se exigen
- Listado y consulta de ejecuciones completadas en modo solo lectura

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

## Fases pendientes, en orden de realización

Se numeran con letras, como B, C y D; las tareas, con la letra y un número.

## Fase E — Autenticación y autorización (antes 13)
| Tarea | Contenido |
|---|---|
| E1 | Usuarios y roles (`ADMIN`, `INSPECTOR`, `VIEWER`): entidades, script Flyway, primer administrador y pantalla de gestión |
| E2 | Página de login, sesión y cierre de sesión |
| E3 | Protección de pantallas y acciones según el rol |
| E4 | Autenticación de `/api` con clave (antes en la API REST, Fase 10) |
| E5 | El inspector se toma del usuario conectado (nueva; hoy se escribe a mano) |
| E6 | Auditoría: quién crea y modifica plantillas, listas y ejecuciones |

Spring Security, login propio con Thymeleaf; modelo `User` y `Role`.

## Fase F — Cambios de diseño (nueva)
| Tarea | Contenido |
|---|---|
| F1 | Pantallas de ejecución e inspección adaptadas a móviles de 6,1 pulgadas (unos 390 px de ancho): sin desplazamiento horizontal, controles grandes y acciones a mano |
| F2 | Constructor visual de plantillas y listas: paleta de casillas con icono (fases, cabeceras, items, elementos y características de cada tipo) que se arrastran y sueltan en el lienzo |
| F3 | Edición en el constructor: propiedades de cada casilla, reordenar y mover arrastrando, eliminar y guardar como versión nueva |
| F4 | Colores e iconos para una lista o una fase: campos nuevos (script Flyway), selección en el constructor, visualización en las pantallas y JSON de la API |
| F5 | Items de tipo foto: en plantillas y listas, foto de cámara o galería al ejecutar, adjunta a la inspección de la fase |
| F6 | Items de tipo GPS: botón en la inspección que guarda latitud y longitud del lugar |

Supuestos: el constructor es una pantalla nueva y el editor actual se mantiene; se hace con Vanilla JS; los colores e iconos definidos en una plantilla se copian a sus listas.

## Fase G — Despliegue en OVH con Easypanel (antes 12, Railway)
| Tarea | Contenido |
|---|---|
| G1 | Configuración de producción: variables, contraseñas y zona horaria |
| G2 | Base de datos y aplicación en Easypanel, con traspaso de datos |
| G3 | Dominio y HTTPS |
| G4 | Copias de seguridad y prueba de restauración |
| G5 | Despliegue automático desde `main` |

Detalle en `docs/despliegue.md`. G1 a G4 hechos: la aplicación está en el VPS con HTTPS y copias de seguridad diarias. G5 instalado (tests en GitHub, rama `produccion` y script de despliegue en el VPS cada 5 minutos); falta ver llegar solo un cambio.

## Fase H — Informes y dashboard (antes 8)
| Tarea | Contenido |
|---|---|
| H1 | Filtro por texto y fechas en el histórico de ejecuciones (hecho) |
| H2 | PDF básico de cualquier ejecución, con un diseño fijo (hecho) |
| H3 | PDF avanzado: el administrador diseña el formato de una lista arrastrando sus partes a una hoja A4 |
| H4 | Excel (XLSX) con las ejecuciones marcadas en el histórico |
| H5 | Dashboard de indicadores con filtros |

fastexcel (Excel); Flying Saucer con OpenPDF (PDF). PDF con tabla de cabeceras, items por color (SI verde, NO rojo, NA gris), fotos y ubicaciones, números de página y versión y fecha al pie. El histórico da acceso a PDF y Excel. Dashboard por estado, inspector y tipo de transporte, con filtro por fechas.

La firma, el logo y los demás tipos nuevos se añaden al PDF y al Excel en la Fase K.

## Fase I — Resto de la API (antes 10)
| Tarea | Contenido |
|---|---|
| I1 | Consultar y listar plantillas |
| I2 | Consultar y listar listas |
| I3 | Buscar ejecuciones y descargar sus informes (PDF y Excel) |
| I4 | Rellenar y completar inspecciones |
| I5 | Documentación OpenAPI/Swagger |

Detalle y seguimiento en `docs/fase I - API.md`.

## Fase J — Notificaciones y alertas (antes 11)
| Tarea | Contenido |
|---|---|
| J1 | Notificaciones en la aplicación |
| J2 | Alertas por email |
| J3 | Webhooks |
| J4 | Suscripciones por usuario |

## Fase K — Nuevos tipos de items y cabeceras (nueva)
| Tarea | Contenido |
|---|---|
| K1 | Items de tipo hora |
| K2 | Items de tipo marcado (casilla) |
| K3 | Items de tipo firma: se firma en pantalla con el dedo o el ratón |
| K4 | Cabeceras de tipo cliente |
| K5 | Cabeceras de tipo logo |

Cada tipo se puede añadir al crear y al modificar plantillas y listas, en el editor clásico y en el constructor visual, y sale en los informes (H2 a H4) y en la API (Fase I). Detalle y seguimiento en `docs/fase K - nuevos tipos.md`.

---

## Decidido, sin fase asignada

- Asignar inspectores a listas concretas: cada inspector rellenará las suyas (decisión del 14/12/2026).

---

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

**Fase activa:** G (G1 a G4 hechos; G5 instalado, falta ver llegar solo un cambio). Fase I completada
**Siguiente tarea:** por decidir entre J y K (con la próxima PR se cierran las pruebas de G5)
**Versión:** 2.0.0-SNAPSHOT
**Tests:** 409 tests, BUILD SUCCESS
