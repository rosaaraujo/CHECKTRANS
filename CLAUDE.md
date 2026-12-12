# CHECKTRANS

@AGENTS.md

## Fase actual: Fase B (refactorización)

El detalle y el seguimiento de cada punto (B00-B31) están en `docs/fase B - refactorizacion.md`.

### Ciclo de trabajo

- Cada punto se hace solo cuando se pide por su número, y de uno en uno.
- Antes de ejecutar un punto, explicarlo con detalle y añadir la explicación a su apartado del documento de la Fase B; se implementa cuando se confirme.
- Implementar, test nuevo o ajustado (patrón AAA), `.\mvnw.cmd test`, anotar estado, fecha, tests, notas y la comprobación hecha en la aplicación (sección "Comprobaciones") en el documento de la Fase B (y en los `.md` afectados) y enseñar el resultado.
- Commit solo si se pide.
- B27 requiere una decisión y B28 requiere visto bueno (dependencia nueva) antes de empezar.

### Estándares

Controller → Service → Repository, DTOs, sin Lombok ni comentarios, inyección por constructor, Thymeleaf + Vanilla JS.

## Otra documentación

- `docs/AGENTS.md`: guía del proyecto e historial de fases.
- `docs/architecture.md`, `docs/domain-model.md`, `docs/roadmap.md`.
