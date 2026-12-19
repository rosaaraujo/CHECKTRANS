# CHECKTRANS

@AGENTS.md

## Fase actual: Fase G (G1 a G4 hechos, G5 instalado, pendiente de ver llegar solo un cambio); Fase I completada (I1 a I5)

Detalle y seguimiento en `docs/fase G - despliegue.md` y `docs/fase I - API.md`, con el mismo ciclo de trabajo.

## Fase H (H1 a H5), completada

Detalle y seguimiento en `docs/fase H - informes.md`, con el mismo ciclo de trabajo.

## Fase F (F1 a F6), completada

Detalle y seguimiento en `docs/fase F - diseño.md`, con el mismo ciclo de trabajo.

## Fase E (E1 a E6), completada

Detalle y seguimiento en `docs/fase E - autenticacion.md`; el ciclo de trabajo de abajo vale también para sus puntos.

## Fase D (D1 y D2), completada

Detalle y seguimiento en `docs/fase D - importacion JSON.md`. El ciclo de trabajo de abajo sigue vigente.

## Fase C (cambios conceptuales y de diseño), completada

El detalle y el seguimiento de cada punto (C01-C07) están en `docs/fase C - cambios conceptuales.md`. Los siete puntos están hechos. La Fase B (`docs/fase B - refactorizacion.md`) está completada.

### Ciclo de trabajo

- Cada punto se hace solo cuando se pide por su número, y de uno en uno.
- Antes de ejecutar un punto, explicarlo con detalle y añadir la explicación a su apartado del documento de la Fase C; se implementa cuando se confirme.
- Implementar, test nuevo o ajustado (patrón AAA), `.\mvnw.cmd test`, anotar estado, fecha, tests, notas y la comprobación hecha en la aplicación (sección "Comprobaciones") en el documento de la Fase C (y en los `.md` afectados) y enseñar el resultado.
- Commit solo si se pide.
- Un cambio en una entidad lleva su script Flyway en `src/main/resources/db/migration`.

### Estándares

Controller → Service → Repository, DTOs, sin Lombok ni comentarios, inyección por constructor, Thymeleaf + Vanilla JS.

## Otra documentación

- `docs/AGENTS.md`: guía del proyecto e historial de fases.
- `docs/architecture.md`, `docs/domain-model.md`, `docs/roadmap.md`.
