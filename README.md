# CHECKTRANS

Sistema de Gesti&oacute;n de Listas de Chequeo de Transportes.

## Stack

| Tecnolog&iacute;a | Versi&oacute;n |
|-------------------|----------------|
| Java              | 21 (LTS)       |
| Spring Boot       | 3.4.4          |
| Thymeleaf         | 3.1.3          |
| Bootstrap         | 5.3.3          |
| JPA / Hibernate   | 3.4.4 / 6.6.11 |
| PostgreSQL        | 16 Alpine      |
| Maven             | 3.9.x          |

## Requisitos

- Java 21 JDK
- Docker Desktop (opcional, para PostgreSQL)
- Maven 3.9+ (opcional, usar wrapper `mvnw`)

## Ejecuci&oacute;n

### Desarrollo (H2 embebido)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Abrir http://localhost:8080

### Producci&oacute;n (PostgreSQL + Docker)

```bash
docker compose up --build
```

### Tests

```bash
./mvnw test
```

## API

`POST /api/templates` y `POST /api/checklists` crean plantillas y listas desde JSON; `POST /api/crearEjecucion` y `GET /api/verEjecucion` crean y consultan ejecuciones (sin autenticaci&oacute;n): `docs/fase D - importacion JSON.md`.

## Perfiles

| Perfil  | BD          | DDL         | Uso              |
|---------|-------------|-------------|------------------|
| default | PostgreSQL  | validate    | Producci&oacute;n |
| dev     | H2 memoria  | create-drop | Desarrollo local |
| test    | H2 memoria  | create-drop | Tests            |

El esquema de PostgreSQL lo crea y actualiza Flyway con los scripts de `src/main/resources/db/migration` (desactivado en `dev` y `test`). Cada cambio en una entidad necesita un script nuevo (`V2__...`); uno ya aplicado no se modifica.

## Estructura

```
es.araujo.checktrans
+-- config/       Configuracion y propiedades
+-- controller/   Controladores Spring MVC
+-- service/      Logica de negocio
+-- repository/   Acceso a datos (Spring Data JPA)
+-- domain/       Entidades JPA y enumeraciones
+-- dto/          Data Transfer Objects
+-- exception/    Excepciones y manejadores globales
```

## Documentaci&oacute;n

- [Arranque](docs/arranque.md)
- [Gu&iacute;a del proyecto](docs/AGENTS.md)
- [Arquitectura](docs/architecture.md), [modelo de dominio](docs/domain-model.md) y [roadmap](docs/roadmap.md)

## Licencia

[MIT](LICENSE). Copyright (c) 2026 MARÍA ROSA ARAÚJO VICENTE.

## Author

Developed and maintained by MARÍA ROSA ARAÚJO VICENTE

Original repository:
https://github.com/rosaaraujo/CHECKTRANS

If you use, modify or redistribute this software,
please preserve the original copyright notice
and MIT license.
