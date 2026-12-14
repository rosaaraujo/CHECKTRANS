# Fase E: autenticación y autorización

Que solo entren usuarios identificados y que cada uno haga lo que su rol permita. Es condición para publicar la aplicación (`docs/despliegue.md`).

## Seguimiento

| Punto | Descripción | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| E1 | Usuarios y roles, primer administrador y pantalla de gestión | Hecho | 14/12/2026 | 202 en verde; probado en la app con PostgreSQL 16 | `V7__usuarios.sql` |
| E2 | Página de login, sesión y cierre de sesión | Hecho | 14/12/2026 | 215 en verde; probado en la app con PostgreSQL 16 | Sin cambios de base de datos |
| E3 | Protección de pantallas y acciones según el rol | Hecho | 14/12/2026 | 222 en verde; probado en la app con PostgreSQL 16 | Sin cambios de base de datos |
| E4 | Autenticación de `/api` con clave | Hecho | 14/12/2026 | 230 en verde; probado en la app con PostgreSQL 16 | Sin cambios de base de datos |
| E5 | El inspector se toma del usuario conectado | Hecho | 14/12/2026 | 235 en verde; probado en la app con PostgreSQL 16 | Sin cambios de base de datos |
| E6 | Auditoría: quién crea y modifica | Hecho | 14/12/2026 | 240 en verde; probado en la app con PostgreSQL 16 | Script `V8__autoria.sql` |

## E1: usuarios y roles

### Qué hace

Crea los usuarios de la aplicación y la pantalla para gestionarlos. **Todavía no protege nada:** no hay login (E2) ni permisos (E3), así que hasta entonces cualquiera puede entrar en la pantalla de usuarios.

### Datos de un usuario

| Campo | Reglas |
|---|---|
| Usuario | Obligatorio y único, de 3 a 50 caracteres (letras, números, `.`, `-`, `_`). Se guarda en minúsculas y no se cambia después |
| Nombre completo | Obligatorio, hasta 100 caracteres. En E5 será el nombre del inspector |
| Email | Opcional. Servirá para las alertas (J2) |
| Contraseña | De 8 a 72 caracteres. Se guarda cifrada con BCrypt y nunca se muestra |
| Rol | `ADMIN`, `INSPECTOR` o `VIEWER` |
| Activo | Un usuario no se borra, se desactiva: su nombre seguirá en la auditoría |

Cada usuario tiene **un solo rol**, así que no hace falta una tabla de roles. Idea de cada uno (el detalle se cierra en E3): `ADMIN`, todo, incluidos los usuarios; `INSPECTOR`, rellena ejecuciones y consulta; `VIEWER`, solo consulta.

### Base de datos

`V7__usuarios.sql` crea la tabla `users` (`user` es palabra reservada en PostgreSQL), con el usuario único. No cambia ninguna tabla existente.

### Primer administrador

Al arrancar, si no hay ningún administrador activo y están definidas las variables `CHECKTRANS_ADMIN_USERNAME` y `CHECKTRANS_ADMIN_PASSWORD`, se crea ese usuario con rol `ADMIN`. Si ya hay un administrador activo, no hace nada; un usuario existente no se convierte en administrador. Si faltan las variables, la aplicación arranca y lo avisa en el log.

Así ninguna contraseña queda en el repositorio, que es público. Se descarta un usuario `admin/admin` fijo en el script Flyway.

### Pantalla

Entrada "Usuarios" en el menú.

- `/users`: lista con usuario, nombre, rol y si está activo.
- `/users/new`: alta.
- `/users/{id}/edit`: nombre, email, rol, activo y, en un bloque aparte, nueva contraseña.

Los errores (usuario repetido, contraseña corta) salen junto al campo. No se puede desactivar ni cambiar de rol al último administrador activo.

### Código

- `User`, `UserRole`, `UserRepository`, `UserService`, `UserController` y sus DTOs.
- Dependencia `spring-security-crypto`, solo para BCrypt. Spring Security completo entra en E2: añadirlo ahora bloquearía toda la aplicación.
- Variables del administrador en `docker-compose.yml` (sin valores) y en `docs/despliegue.md`.

### Fuera de E1

Login, permisos, cambio de la propia contraseña, recuperación por email y API de usuarios.

### Tests

Servicio (alta, usuario repetido, contraseña cifrada, último administrador, creación del primer administrador), controlador (lista, alta y errores) y migración `V7`.

### Notas de la implementación

- Las reglas de negocio (usuario repetido, contraseña demasiado larga, último administrador) lanzan `UserRuleException` con el campo afectado.
- La contraseña admite 72 bytes, el límite de BCrypt: con acentos o eñes caben menos de 72 caracteres.
- `docker-compose.yml` toma las dos variables del entorno o de un fichero `.env`, que queda fuera de git.
- `DatabaseMigrationTest` pasa a contar 7 migraciones.

### Clases de test

`UserServiceTest` (8), `UserControllerTest` (7) y `UserMigrationTest` (1).

## E2: login, sesión y cierre de sesión

### Qué hace

Para usar las pantallas hay que entrar con usuario y contraseña. **No distingue roles todavía** (E3): cualquier usuario que entre puede hacer todo, incluido gestionar usuarios.

### Qué queda abierto sin login

| Ruta | Motivo |
|---|---|
| `/login`, estilos, scripts e iconos | Para ver la propia página de entrada |
| `/api/**` | Sigue abierta hasta E4, que le pone clave. **Permite crear plantillas, listas y ejecuciones sin identificarse** |
| `/actuator/health` | Comprobación de que la aplicación está viva (G) |
| `/h2-console` | Solo en el perfil `dev`, donde está activada |

Todo lo demás lleva a `/login`.

### Comportamiento

- Pantalla de entrada propia, con usuario (no distingue mayúsculas) y contraseña.
- Después de entrar se va a la página que se había pedido.
- El mensaje de error es siempre "Usuario o contraseña incorrectos", también si el usuario está desactivado, para no revelar qué usuarios existen.
- En el menú se ve el nombre del usuario y el botón "Salir".
- La sesión caduca tras **8 horas sin actividad**, para que no se pierda una inspección a medio rellenar. Si caduca, lo escrito y no guardado se pierde.
- Al desactivar un usuario, o cambiarle el rol o la contraseña, se cierran sus sesiones.
- Tras 5 intentos fallidos seguidos, ese usuario queda bloqueado 15 minutos. El contador está en memoria y se borra al reiniciar.

### Antes de actualizar

Sin un administrador no se puede gestionar la aplicación: si no hay ninguno activo, hay que arrancar con `CHECKTRANS_ADMIN_USERNAME` y `CHECKTRANS_ADMIN_PASSWORD`.

### Código

- `spring-boot-starter-security` en lugar de `spring-security-crypto`, `thymeleaf-extras-springsecurity6` para el menú y `spring-security-test` para los tests.
- `SecurityConfig` (rutas, login, cierre de sesión), un servicio que carga el usuario desde `UserRepository`, `LoginController` y `login.html`.
- La protección CSRF queda activa. Los formularios ya usan `th:action`, que añade el token solo. En `/api` se desactiva.
- Sin cambios de base de datos. Las sesiones van en memoria: reiniciar la aplicación obliga a volver a entrar.

### Fuera de E2

Permisos por rol (E3), clave de `/api` (E4), "recordarme", cambiar la propia contraseña, recuperarla por email y cookie solo HTTPS (G).

### Tests

Entrada correcta, errónea, con usuario desactivado y bloqueado; rutas protegidas y abiertas; cierre de sesión y de sesiones al desactivar. Los tests de controlador actuales se ejecutan sin los filtros de seguridad, que se prueban aparte.

### Notas de la implementación

- Rutas, login y cierre de sesión en `SecurityConfig`; bloqueo y cierre de sesiones en `SecurityEventsListener`.
- `UserService` publica `UserAccessChangedEvent` y las sesiones se cierran al confirmarse la transacción.
- Cambiar la propia contraseña también cierra la sesión. Cambiar la contraseña de un usuario bloqueado lo desbloquea.
- Un formulario enviado con la sesión caducada lleva a la pantalla de entrada en lugar de a un error 403.

### Clases de test

`SecurityTest` (9) y `LoginAttemptServiceTest` (3).

## E3: permisos por rol

### Qué hace

Cada usuario solo puede ver y hacer lo que permite su rol. La regla se comprueba en el servidor y, además, se ocultan los botones de lo que no se puede hacer.

### Permisos

| Acción | `ADMIN` | `INSPECTOR` | `VIEWER` |
|---|---|---|---|
| Ver plantillas, listas, versiones y ejecuciones | Sí | Sí | Sí |
| Crear, editar y desactivar plantillas | Sí | No | No |
| Crear, editar y borrar listas | Sí | No | No |
| Iniciar una ejecución | Sí | Sí | No |
| Rellenar, guardar y completar inspecciones | Sí | Sí | No |
| Reabrir la última inspección | Sí | Sí | No |
| Aprobar o rechazar una ejecución | Sí | No | No |
| Gestionar usuarios | Sí | No | No |
| Pantalla de ejemplos de diseño (`/demo-ui`) | Sí | No | No |

El inspector no aprueba ni rechaza para que no revise su propio trabajo.

### Comportamiento

- El menú solo muestra "Nueva", "Usuarios" y "UI" al administrador.
- Quien no puede rellenar ve la ejecución en modo lectura.
- Entrar a mano en una dirección no permitida muestra una página "No tiene permiso" (403).
- Las reglas son por ruta y por tipo de petición: cualquier envío de formulario que no esté permitido expresamente queda solo para `ADMIN`, también el de las pantallas que se añadan después.

### Código

- Reglas en `SecurityConfig`.
- `sec:authorize` en las vistas y `error/403.html`.
- Sin cambios de base de datos.

### Fuera de E3

`/api` (E4), asignar inspectores a listas concretas y permisos configurables.

La asignación de inspectores a listas **se hará en una fase posterior**. Hasta entonces, un inspector puede rellenar cualquiera.

### Tests

Para cada rol, acciones permitidas y denegadas, y botones visibles u ocultos.

### Notas de la implementación

- Las reglas están en `SecurityConfig`: lo que no sea leer ni rellenar una ejecución queda para `ADMIN`.
- En modo lectura, los campos de la inspección actual van dentro de un `fieldset` desactivado.
- El aviso técnico del servidor ya no se muestra sobre la página 403.
- Los tests de vistas se ejecutan como administrador.

### Clases de test

`RolePermissionsTest` (7).

## E4: clave para `/api`

### Qué hace

Las otras aplicaciones tienen que enviar una clave en cada petición a `/api`. Sin ella, o con una equivocada, no se crea ni se consulta nada.

```
X-API-Key: <clave>
```

### La clave

- **Una sola clave** para todas las aplicaciones, en la variable de entorno `CHECKTRANS_API_KEY`. No se guarda en el repositorio ni en la base de datos.
- Debe tener al menos 32 caracteres. Para generar una en PowerShell:

```powershell
$b = New-Object byte[] 32; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

- **Si no está definida, o es más corta, la API queda cerrada** y se avisa en el log. La aplicación arranca igual.
- Para cambiarla se cambia la variable, se reinicia y se actualizan las aplicaciones que la usan.

La alternativa sería una clave por aplicación, gestionada desde una pantalla, para poder retirar una sin afectar a las demás. Necesita tabla nueva y más pantallas; se puede añadir después sin cambiar la cabecera que envían las aplicaciones.

### Comportamiento

- Vale para todo `/api/**`, incluidas las consultas.
- Sin clave válida responde **401** con el mismo formato de error que el resto de la API.
- Haber entrado en la aplicación desde el navegador **no** da acceso a `/api`: solo la clave. Así una página ajena no puede usar la sesión de alguien para crear datos.
- La clave no da acceso a las pantallas y no se escribe en el log.
- La clave viaja en la cabecera, así que en producción hace falta HTTPS (G3).

### Código

- Una cadena de seguridad propia para `/api`, sin sesión, con un filtro que compara la clave.
- La variable en `docker-compose.yml` (sin valor), en `docs/despliegue.md` y en los ejemplos de `docs/fase D - importacion JSON.md`.
- Sin cambios de base de datos.

### Fuera de E4

Claves por aplicación, permisos por clave, caducidad y límite de peticiones.

### Tests

Sin clave, clave errónea, clave correcta, API sin clave configurada y sesión de navegador sin clave. Los tests actuales de la API pasan a enviar la cabecera.

### Notas de la implementación

- `ApiKeyFilter` compara la clave en tiempo constante; `SecurityConfig` tiene una cadena sin sesión para `/api/**`.
- Los espacios al principio y al final de la variable se ignoran.
- La clave de los tests está en `src/test/resources/application.yml` y solo sirve para ellos.

### Clases de test

`ApiKeyTest` (5) y `ApiKeyNotConfiguredTest` (1).

## E5: el inspector es el usuario conectado

### Qué hace

Al rellenar una inspección, el inspector ya no se escribe: es el **nombre completo** del usuario que ha entrado.

| Quién rellena | Campo "Inspector" |
|---|---|
| `INSPECTOR` | Su nombre, ya puesto y sin poder cambiarlo |
| `ADMIN` | Su nombre, ya puesto; puede cambiarlo, para anotar una inspección hecha por otra persona |
| `VIEWER` | Solo lectura, como ahora |

### Comportamiento

- Para un inspector, el nombre lo pone el servidor al guardar o completar; lo que llegue del formulario no cuenta.
- Si otro inspector sigue una inspección a medias, queda a nombre de quien la guarda el último. Las inspecciones ya completadas no cambian.
- Al reabrir una inspección, pasa a nombre de quien la vuelve a guardar.
- Se guarda el nombre como texto: si luego se cambia el nombre del usuario, las inspecciones antiguas conservan el anterior.
- La API no cambia: `crearEjecucion` sigue tomando el inspector del JSON.

### Código

- `ChecklistExecutionController` obtiene el nombre del usuario conectado y `execution/detail.html` lo muestra.
- Sin cambios de base de datos.

### Fuera de E5

Asignar inspectores a listas (fase posterior) y relacionar cada inspección con el usuario por su identificador (E6 trata quién crea y modifica).

### Tests

Guardar y completar como inspector (también enviando otro nombre), como administrador con y sin cambiar el nombre, y el campo en pantalla para cada rol.

### Notas de la implementación

- Si la inspección ya tiene un inspector guardado, el administrador lo ve y lo conserva; su nombre solo se propone cuando está vacío.
- El nombre se lee del usuario al abrir y al guardar, así que un cambio de nombre se aplica sin volver a entrar.

## E6: quién crea y modifica

### Qué hace

Junto a las fechas "Creado" y "Actualizado" se muestra **quién** fue.

| Dónde | Qué se guarda |
|---|---|
| Plantillas y sus versiones | Quién la creó y quién la modificó por última vez |
| Listas y sus versiones | Quién la creó y quién la modificó por última vez |
| Ejecuciones | Quién la inició y quién la tocó por última vez (también al aprobar, rechazar o reabrir) |
| Inspecciones | Quién la completó, aunque en el campo "Inspector" figure otra persona |

### Comportamiento

- Se guarda el nombre de usuario y en pantalla se muestra el nombre completo.
- Lo creado o modificado por la API figura como `api`: la clave es una sola y no distingue aplicaciones.
- Cambiar una fase, un item o una cabecera cuenta como modificar su plantilla o lista.
- Lo ya existente queda sin autor y se muestra con un guion.

### Alcance

Se guarda el **último** cambio, no un historial. Un historial de todos los cambios (quién, cuándo y qué valor había antes) es bastante más trabajo y necesita sus propias pantallas; puede ser una tarea posterior. Los borrados solo se anotan en el log.

### Código

- Script Flyway `V8` con las columnas `created_by`, `updated_by` y `completed_by`.
- Auditoría de Spring Data, que toma el usuario de la sesión.
- Las pantallas de detalle y de versiones muestran el autor. La respuesta de la API no cambia.

### Tests

Crear y modificar con un usuario y con la API, modificar un hijo de una plantilla, completar una inspección y datos anteriores sin autor.

### Notas de la implementación

- Editar una plantilla o una lista crea una versión nueva y actualiza la cabecera, así que el cambio de una fase o un item queda a nombre de quien guarda.
- Guardar, completar o reabrir una inspección cuenta como cambio de la ejecución.
- `CurrentAuthor` toma el usuario conectado y `AuthorNames` traduce el nombre de usuario al nombre completo.
- Cambia también la fecha "Actualizado" de una ejecución: antes solo cambiaba al cambiar de estado.

### Clases de test

`AuthorshipTest` (5).

## Comprobaciones

E1, 14/12/2026, contra un PostgreSQL 16 desechable:

- Flyway llega a la versión 7 y Hibernate valida el esquema.
- Con las variables definidas se crea el primer administrador y aparece en la lista.
- Alta de un inspector; usuario repetido y datos no válidos muestran el error junto al campo.
- No deja cambiar el rol al único administrador.
- Desactivar un usuario y cambiar su contraseña funcionan; en la base de datos las contraseñas están cifradas.

E2, 14/12/2026, contra un PostgreSQL 16 desechable:

- Sin sesión, `/users` y `/templates` llevan a la pantalla de entrada.
- Se entra con el nombre en mayúsculas y aparecen el usuario y "Salir" en el menú.
- Un alta de usuario desde el formulario sigue funcionando.
- "Salir" vuelve a la entrada con su aviso.
- `/api` responde sin sesión.

E3, 14/12/2026, contra un PostgreSQL 16 desechable:

- El usuario de consulta ve la ejecución con los campos desactivados y sin botones, y en el menú no tiene "Nueva", "Usuarios" ni "UI".
- El inspector guarda una inspección y tiene "Guardar", "Completar inspección" y "Reabrir".
- `/users` y `/templates/new` muestran "No tiene permiso" a quien no es administrador.

E4, 14/12/2026, contra un PostgreSQL 16 desechable:

- Sin clave o con una errónea, `/api` responde 401 y no crea sesión.
- Con la clave, `POST /api/templates` crea la plantilla de ejemplo.
- La clave no abre las pantallas: `/users` sigue llevando a la entrada.

Cambio en el primer administrador, 14/12/2026: una base con usuarios pero sin administrador (creados mientras la pantalla de usuarios estaba abierta, en E1) no permitía crear ninguno. Ahora el administrador se crea cuando no hay ninguno activo.

E5, 14/12/2026, contra un PostgreSQL 16 desechable:

- El inspector ve su nombre en solo lectura y, aunque envíe otro, se guarda el suyo.
- El administrador ve el nombre guardado y puede cambiarlo.

E6, 14/12/2026, contra un PostgreSQL 16 desechable:

- Flyway aplica `V8`.
- La plantilla y la lista creadas por la API muestran `api`.
- La ejecución iniciada y completada por un inspector muestra su nombre completo.
