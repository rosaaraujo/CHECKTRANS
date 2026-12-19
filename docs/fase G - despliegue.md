# Fase G: despliegue en OVH con Easypanel

Guía de instalación: `docs/despliegue.md`. No se publica nada en G1.

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| G1 | Configuración de producción: variables, contraseñas y zona horaria | Hecho | 14/12/2026 | 280 en verde | Probado con la imagen en contenedores aparte |
| G2 | Base de datos y aplicación en Easypanel, con traspaso de datos | Hecho | 15/12/2026 | Sin cambios de código | Base vacía; en marcha sin dominio |
| G3 | Dominio y HTTPS | Hecho | 15/12/2026 | Sin cambios de código | Subdominio de Easypanel con HTTPS; puerto de destino 8080 |
| G4 | Copias de seguridad y prueba de restauración | Hecho | 17/12/2026 | Sin cambios de código | Copia diaria en el VPS, descarga automática al equipo de la propietaria y restauración probada |
| G5 | Despliegue automático desde `main` | Instalado; pendiente de ver llegar solo un cambio | 19/12/2026 | Script con servidor simulado (9 casos) | Opción completa: tests en GitHub, rama `produccion` y script en el VPS |

## G1: configuración de producción

Objetivo: que la misma imagen sirva para el VPS sin contraseñas en el repositorio, con la hora de España y preparada para estar detrás del HTTPS de Easypanel.

### Situación actual

- **Hora:** el contenedor funciona en UTC, así que la aplicación local guarda las fechas una hora atrasadas en invierno y dos en verano. `checktrans.app.timezone` está en `checktrans.yml`, pero no se usa.
- **Contraseñas:** la de la base de datos (`checktrans`) está escrita en `application.yml` y `docker-compose.yml`. El administrador y la clave de la API ya vienen de variables.
- **Proxy:** la aplicación no tiene en cuenta las cabeceras `X-Forwarded-*`, así que detrás de Easypanel puede redirigir a `http://`.
- **Cookie de sesión:** no está marcada como `Secure`.
- **Contenedor:** la aplicación se ejecuta como `root`.

### Qué se haría

1. **Perfil `prod`** (`application-prod.yml`), activado con `SPRING_PROFILES_ACTIVE=prod`:
   - dirección, usuario y contraseña de la base de datos obligatorios, sin valor por defecto: si falta uno, no arranca;
   - cookie de sesión `Secure`;
   - cabeceras del proxy, para que las redirecciones sean `https://`.
2. **Zona horaria:** `TZ=Europe/Madrid` en el `Dockerfile`, modificable con la variable.
3. **Usuario sin privilegios** en el `Dockerfile`.
4. **`.env.example`** con todas las variables de producción, sin valores reales.
5. **`docker-compose.yml`:** la contraseña de la base local pasa a variable, con `checktrans` por defecto.
6. **`docs/despliegue.md`:** poner al día las variables y las migraciones, y quitar el Basic Auth (la aplicación ya tiene inicio de sesión, y bloquearía la API).

La aplicación local sigue igual: `http://` en el 8080 y `https://` en el 8443, sin el perfil `prod`.

### Fuera de G1

Crear los servicios en Easypanel (G2), el dominio y su certificado (G3), las copias (G4) y el despliegue automático (G5).

### Fechas ya guardadas

Las fechas guardadas en la base local seguirán en UTC. Si esos datos se van a llevar al VPS (G2), se pueden corregir con un script; si son de prueba, no hace falta.

### Comprobaciones previstas

- Tests: el perfil `prod` marca la cookie como `Secure`, respeta las cabeceras del proxy y no arranca sin la contraseña de la base.
- A mano: arrancar la imagen con el perfil `prod` en un contenedor aparte y comprobar la hora, el usuario del proceso y las redirecciones.

### Comprobaciones

- 14/12/2026, imagen con el perfil `prod` y sin variables: no arranca y dice cuáles faltan.
- Con las variables: aplica las 11 migraciones, el registro sale en hora de Madrid, el proceso corre con el usuario 10001, la cookie es `Secure` y con `X-Forwarded-Proto: https` redirige a `https://`.
- Sin el perfil `prod` y con el certificado local montado, el HTTPS del 8443 sigue respondiendo.
- La aplicación local no se ha reconstruido con estos cambios.

## G2: base de datos y aplicación en Easypanel

Objetivo: dejar la aplicación arrancada en el VPS, todavía **sin dominio ni acceso desde internet**. Los pasos están en `docs/despliegue.md` (apartados 2 a 4). No cambia el código.

### Quién hace qué

Los pasos se hacen en el panel de Easypanel y en el VPS. Las contraseñas (base de datos, administrador y clave de la API) las genera y las escribe la propietaria; no se anotan en el repositorio ni en la conversación. Las indicaciones se dan paso a paso, revisando con ella lo que muestre cada pantalla.

### Pasos

1. Comprobar que el VPS tiene memoria y disco para construir la imagen con Maven.
2. Crear el proyecto `checktrans` y el servicio Postgres 16 `db`, sin puerto publicado.
3. Crear el servicio `app` desde GitHub, rama `main`, con `Dockerfile` y las variables de `.env.example`.
4. Desplegar sin añadir dominio. Si Easypanel crea uno automático, quitarlo hasta G3.
5. Revisar el registro: migraciones, hora de Madrid, «Started» y el aviso de primer administrador creado.
6. Desde la consola del servicio: `curl -s http://localhost:8080/actuator/health`.

No se podrá iniciar sesión hasta G3, porque la cookie de sesión solo viaja por HTTPS.

### Datos

En local hay 3 plantillas, 6 listas, 15 ejecuciones, 2 fotos y 3 usuarios (9 MB).

- **Empezar de cero (elegido el 14/12/2026):** Flyway crea la base vacía y el primer administrador sale de las variables.
- **Llevar los datos:** se restaura el volcado antes del primer arranque de `app`. Van también los usuarios con sus contraseñas locales, que habría que cambiar, y las fechas anteriores a G1 quedan en UTC.

### Fuera de G2

Dominio y HTTPS (G3), copias (G4) y despliegue automático (G5).

### Comprobaciones

- 15/12/2026, VPS: 4 procesadores, 3,5 GB de memoria disponible y 40 GB de disco libres; el servidor tiene otros servicios.
- Proyecto `checktrans` con los servicios `db` (host interno `checktrans_db`, usuario `postgres`, base `checktrans`) y `app`.
- La imagen se construye en el VPS; el registro muestra la hora de Madrid, «Started» y «Creado el primer administrador».
- Desde la consola de `app`, `/actuator/health` responde `UP`.
- Sin comprobar hasta G3: el inicio de sesión y la API desde fuera.

## G3: dominio y HTTPS

Objetivo: abrir la aplicación desde el navegador con una dirección `https://` y poder iniciar sesión y usar la API. No cambia el código.

### Situación actual

- La aplicación corre en el VPS pero sin dominio: Easypanel (con Traefik delante) solo enruta a los servicios que tienen uno.
- La cookie de sesión es `Secure`, así que sin HTTPS el navegador no la guarda y no se puede iniciar sesión.
- No hay dominio propio, así que se usa el subdominio gratuito que ofrece Easypanel.

### Dominio

- **Elegido: subdominio que genera Easypanel**, con la forma `checktrans-app.<id>.easypanel.host`. Es gratuito y el certificado se pide solo; la dirección es larga y no se puede elegir.
- **Alternativa futura: dominio propio.** Se compra un dominio (unos 10 € al año), se crea un registro `A` hacia la IP del VPS y se añade en el servicio. Cambiar de uno a otro es trivial, porque la aplicación no guarda su dirección.

### Pasos

1. En Easypanel, servicio `app`, pestaña «Dominios»: Easypanel ya había creado el subdominio al crear el servicio (en G2 no se quitó), con el destino `http://checktrans_app:80/`.
2. Editar el dominio y poner el destino en protocolo `HTTP` y puerto `8080` (el de la aplicación, no el 8443 local). Con el puerto 80 o con el protocolo HTTPS, Easypanel responde «Service is not reachable».
3. Activar HTTPS: Traefik pide el certificado a Let's Encrypt y renueva solo.
4. Esperar a que salga el candado (puede tardar un par de minutos) y abrir `https://<dominio>/login`.
5. Iniciar sesión con el administrador de las variables del servicio.
6. Probar la API con la clave: `curl -H "X-API-Key: <clave>" https://<dominio>/api/...`.
7. Cambiar la contraseña del administrador desde la aplicación si se desea, y crear los usuarios inspector y consulta.

No hace falta reiniciar la aplicación: `server.forward-headers-strategy: native` ya está en el perfil `prod`, de modo que detrás de Traefik las redirecciones salen como `https://`.

### Riesgos y cómo se evitan

- **Exposición:** desde que haya dominio, cualquiera puede ver la pantalla de acceso. Está protegida por el login y por la clave de la API en `/api/**`; las contraseñas son las que escribió la propietaria y no están en el repositorio.
- **Certificado que no sale:** suele ser que el dominio no resuelve todavía; se espera y se reintenta.
- **Otros servicios del VPS:** no se tocan; el dominio se añade solo al servicio `app`.

### Fuera de G3

Copias de seguridad (G4) y despliegue automático (G5).

### Comprobaciones previstas

- El candado en el navegador y la redirección de `http://` a `https://`.
- Inicio de sesión como administrador, y comprobar que cada rol ve lo suyo.
- Una llamada a la API con la clave y otra sin ella (debe dar 401).
- A mano desde el móvil: abrir la dirección, iniciar sesión y probar un item GPS (que exige HTTPS).

### Comprobaciones

- 15/12/2026, destino del dominio en `http://checktrans_app:8080/` con HTTPS activado en el dominio: sale la página de inicio de sesión con el candado.
- `http://` redirige a `https://`.
- Inicio de sesión con el administrador de las variables; desde él se crean usuarios de otros roles.
- API: sin clave responde 401 y con clave deja pasar.
- Móvil: item GPS con ubicación por HTTPS.
- Pendiente a más largo plazo: dominio propio, si se quiere una dirección más corta.

## G4: copias de seguridad y prueba de restauración

Objetivo: que los datos del VPS se copien solos, fuera del VPS, y haber comprobado de verdad que una copia se puede restaurar. No cambia el código.

### Qué hay que copiar

- **La base de datos `checktrans` del servicio `db`**, y nada más: plantillas, listas, ejecuciones, usuarios y también las **fotos**, que se guardan en la tabla `checklist_execution_photos`. La aplicación no usa volúmenes ni ficheros aparte.
- **Las variables del servicio `app`** (contraseñas, clave de la API) no van en la copia de la base. Se guardan en un gestor de contraseñas, fuera del VPS y del repositorio.
- La imagen de la aplicación no hace falta: sale de `main` en GitHub.

### Opciones

1. **Copias de Easypanel en el servicio `db`** (pestaña «Backups»): volcado programado (por defecto, cada noche a las 02:00 según la hora del servidor) a un almacenamiento compatible con S3, con número máximo de copias. Es lo más cómodo. La documentación de Easypanel indica que las copias programadas pueden exigir licencia; se comprueba en el panel. Requiere un espacio S3 (OVH Object Storage, Backblaze B2 u otro), que crea la propietaria.
2. **Script en el VPS** (`pg_dump` desde cron, con rotación) más copia a otro sitio. Sin licencia ni S3, pero hay que mantenerlo y tocar el servidor.
3. **Copia manual** a tu equipo, con `pg_dump` por SSH. Gratis y sencilla, pero depende de acordarse.

### Propuesta

Opción 1 si el panel la permite sin coste; si no, la 2. Una copia manual (opción 3) antes de cada actualización que traiga migraciones, como ya dice `docs/despliegue.md`.

### Pasos

1. En la pestaña «Backups» de `db`, ver si hay copias programadas y qué pide (licencia, destino).
2. Crear el destino S3 (la propietaria, con sus datos) y añadirlo en los proveedores de almacenamiento de Easypanel. Las claves del bucket no se pegan en la conversación ni en el repositorio.
3. Programar la copia de la base `checktrans` (cada noche; conservar unas 14) y lanzarla una vez a mano.
4. Comprobar que el archivo aparece en el destino y que no está vacío.
5. **Prueba de restauración sin tocar producción:** bajar la copia al equipo y restaurarla en un Postgres 16 desechable en Docker, no en el VPS. Comprobar que están las 11 migraciones de Flyway y los datos, y arrancar la aplicación contra esa base para entrar con el administrador.
6. Documentar el procedimiento de restauración en el VPS (parar `app`, restaurar, arrancar) en `docs/despliegue.md`.
7. Repetir la prueba de restauración de vez en cuando.

### Riesgos y cómo se evitan

- **Copias en el mismo VPS:** si el servidor se pierde, se pierden con él. Por eso el destino está fuera.
- **Copias que no se pueden restaurar:** se descubre tarde. Por eso el paso 5.
- **Datos personales en las copias** (usuarios y contraseñas cifradas): el bucket debe ser privado y la copia bajada al equipo no se sube al repositorio ni se comparte.
- **Coste:** unos céntimos al mes por el almacenamiento, según el proveedor.

### Fuera de G4

Despliegue automático (G5), copia de las variables del servicio (a mano, en el gestor de contraseñas) y recuperación ante desastres del VPS completo.

### Comprobaciones previstas

- El archivo de copia aparece en el destino tras la primera ejecución y tras la programada de la noche.
- Restauración en un contenedor aparte: 11 migraciones, número de plantillas, listas, ejecuciones, fotos y usuarios igual al del VPS.
- La aplicación arranca contra la base restaurada y deja entrar con el administrador.

### Comprobaciones

- 15/12/2026, Easypanel: copia diaria de la base `checktrans` (`0 2 * * *`, retención 14) con el proveedor `localdisk`, el único que había. No ha pedido licencia.
- `localdisk` es el disco del propio VPS: `/etc/easypanel/backups/checktrans/db/`.
- Primera copia, lanzada a mano: `Success`, 428 kB, sin daños. Aunque se llama `.sql.gz`, contiene el formato propio de Postgres y se restaura con `pg_restore`.
- Restauración en un Postgres 16 desechable del equipo, sin errores: 11 migraciones, 1 plantilla, 1 lista, 2 ejecuciones, 2 fotos y 2 usuarios.
- La aplicación arranca con la base restaurada y la propietaria entra con su administrador y ve los datos y las fotos.
- Restauración sobre una base que ya tenía datos, tras borrar las fotos: las recupera.
- El servidor está en UTC: si el cron usa esa hora, la copia se hace a las 03:00 de España en invierno y a las 04:00 en verano.

### Copia fuera del VPS: en el equipo de la propietaria

Elegido el 15/12/2026 frente a OVH Object Storage: sin coste, a cambio de que solo se descarga con el equipo encendido.

1. **Clave SSH propia para las copias**, distinta de la personal y limitada en el VPS a una sola acción: entregar la última copia. No permite abrir una sesión ni ejecutar otra cosa.
2. **Script de PowerShell** `scripts/copia-vps.ps1`: descarga la última copia, comprueba que no está dañada, conserva las 30 últimas y anota el resultado en un registro. Si la descarga falla, no borra ninguna anterior.
3. **Carpeta de destino fuera del repositorio:** `C:\Users\administrator\checktrans-copias`.
4. **Tarea programada de Windows**, cada día a las 09:00. Si el equipo estaba apagado, se ejecuta después de encenderlo e iniciar sesión. Usa una copia del script guardada en la carpeta de destino, para no depender de la rama del repositorio: si el script cambia, hay que volver a copiarlo.

La dirección del VPS y la clave no se guardan en el repositorio.

- 15/12/2026, script probado con un servidor SSH desechable y la clave limitada: descarga idéntica al original; detecta copia cortada, contenido que no es un volcado, servidor sin respuesta, clave no autorizada y falta de copias nuevas, sin borrar las anteriores; conserva solo las indicadas. La clave no ejecuta otros comandos.
- Clave, carpeta y tarea programada creadas en el equipo.
- 16/12/2026, clave autorizada en el VPS: la tarea programada, lanzada a mano a las 17:05, descarga la copia (`OK`, 418 KB). La ejecución automática de las 11:36, anterior a la autorización, falló con «Permission denied» y lo anotó.
- La copia descargada es idéntica a la bajada a mano el 15/12/2026: en el VPS no hay ninguna posterior, así que **la copia nocturna de Easypanel no se ha hecho**.
- Con el cron de Easypanel cada 5 minutos tampoco se hace ninguna copia: en esta instalación solo funciona el botón manual. No se ha confirmado la causa; su documentación indica que las programadas pueden exigir licencia.
- Se sustituye por `scripts/copia-diaria.sh`, lanzado por `cron` en el VPS a las 02:00 UTC, en la misma carpeta y con 14 copias. Probado en el equipo con un `docker` simulado: copia idéntica, retención, y sin restos ni borrados si el volcado falla, sale vacío o la base está parada.
- 16/12/2026, script instalado en el VPS y lanzado a mano: `OK`, 547.689 bytes. La tarea del equipo descarga esa misma copia nueva y la da por válida.
- 17/12/2026, las dos copias se hacen solas: la del VPS a las 02:00 UTC (`OK`, 547.685 bytes) y la descarga, lanzada por el Programador de tareas, con el mismo tamaño. La descarga empezó a las 10:42 en vez de a las 09:00; no se ha averiguado la causa.
- La copia descargada ese día se restaura sin errores en una base PostgreSQL 16 desechable: 1 plantilla, 1 lista, 3 ejecuciones, 3 fotos y 2 usuarios.

### Sin probar

- La restauración en el propio VPS no se ha probado, ni el botón de restaurar de Easypanel.

## G5: despliegue automático desde `main`

Objetivo: que al fusionar un cambio en `main` el servidor se actualice solo, pero únicamente si pasan los tests y después de hacer una copia de la base de datos.

### Por qué no basta el «Auto Deploy» de Easypanel

Easypanel puede desplegar con cada cambio en `main`, pero lo hace al momento: sin pasar los tests y sin copia previa. Además necesita un token de GitHub guardado en el servidor. Una migración defectuosa llegaría a los datos reales sin copia reciente.

### Propuesta

1. **GitHub pasa los tests** con cada cambio en `main` y en cada PR (GitHub Actions, sin coste en un repositorio público).
2. **Si pasan**, GitHub adelanta una rama nueva, `produccion`, hasta ese punto. Si fallan, `produccion` no se mueve y el servidor no se entera. Los cambios que solo tocan documentación tampoco la mueven.
3. **El servidor mira `produccion` cada 5 minutos.** Si ha cambiado:
   1. hace la copia con `checktrans-copia`; si falla, no actualiza;
   2. pide a Easypanel que despliegue, con su dirección de despliegue («Deployment Trigger»);
   3. espera a que arranque la versión nueva y responda;
   4. anota el resultado en `/var/log/checktrans-despliegue.log`.

Easypanel pasa a construir desde `produccion` en vez de desde `main`.

El servidor pregunta a GitHub, y no al revés. Así no hay que guardar en GitHub ninguna clave ni dirección del servidor, ni abrir ningún puerto.

### Si algo falla

- **Tests:** GitHub avisa por correo y el servidor sigue como estaba.
- **Copia, construcción o arranque:** queda `ERROR` en el registro y no se reintenta con esa misma versión hasta que haya otra o se lance a mano. Nadie recibe un aviso: hay que mirar el registro.
- **Volver atrás no es automático.** Las migraciones no se deshacen solas: se corrige con otro cambio en `main` o se restaura la copia, como en `docs/despliegue.md`.

### Quién hace qué

- **En el repositorio:** `.github/workflows/tests.yml` y `scripts/despliegue-vps.sh`, con su documentación.
- **La propietaria:** permitir en GitHub que la acción escriba en el repositorio, si no lo está; cambiar la rama en Easypanel; e instalar el script en el VPS. La dirección de despliegue lleva un código secreto: se guarda solo en el VPS, en un archivo que únicamente lee `root`, y no se pega en la conversación.

### Lo que cambia en el día a día

- Fusionar en `main` equivale a publicar: llega al servidor en unos 10 o 15 minutos, con un corte breve al reiniciar, sea la hora que sea.
- Para pausarlo, se comenta la línea de `cron` en el VPS. El botón **Deploy** sigue funcionando.
- Más copias: cada actualización cuenta entre las 14 que se conservan.

### Alternativa más sencilla

Dejar solo los tests en GitHub (paso 1) y seguir pulsando **Deploy** a mano tras la copia. Menos piezas, y la actualización ocurre cuando se decide.

### Fuera de G5

Volver atrás automáticamente, avisos por correo o móvil y un servidor de pruebas.

### Comprobaciones previstas

- Los tests pasan en GitHub; con un test roto en una rama de prueba, la PR sale en rojo y `produccion` no se mueve.
- El script, con un servidor simulado: sin cambios no hace nada; con cambios, copia y despliega; si la copia o el arranque fallan, lo anota y no insiste; dos ejecuciones a la vez no se pisan.
- En el VPS: un cambio pequeño llega solo, con su copia previa y los datos intactos.

### Implementación (18/12/2026)

Elegida la opción completa.

- `.github/workflows/tests.yml`: tests con Java 21 en cada PR, en cada cambio de `main` y a mano; si fallan, guarda los informes 7 días. Tras pasar en `main`, el trabajo `produccion` adelanta esa rama sin forzar: la crea la primera vez, no la mueve si ya incluye el cambio y la deja quieta si solo cambian `docs/`, `scripts/`, `.github/` o `.md` de la raíz, que no entran en la imagen.
- `scripts/despliegue-vps.sh`, instalado como `/usr/local/bin/checktrans-despliegue`: cerrojo con `flock`, configuración en `/etc/checktrans/despliegue.conf` (solo `root`, 600, o no sigue), última versión tratada en `/var/lib/checktrans/desplegado` y opción `--forzar`. La primera ejecución solo toma nota de la versión. La versión se anota antes de intentar el despliegue, para no repetir uno fallido.
- La documentación de Easypanel no dice qué método admite la dirección de despliegue: el script prueba `POST` y, si falla, `GET`.
- Se da por arrancada la versión nueva cuando hay un contenedor del servicio que antes no estaba y la dirección de salud responde `UP`.
- Instalación y uso: `docs/despliegue.md`, apartado "Despliegue automático".

### Comprobaciones

- 18/12/2026, script en un Ubuntu 24.04 desechable con `git`, `docker`, `curl` y `checktrans-copia` simulados:
  - configuración con permisos 644: `ERROR`, sin hacer nada;
  - primera vez: `INICIO`, sin copia ni despliegue; sin cambios: nada, ni una línea en el registro;
  - cambio: copia, petición y `OK`;
  - copia fallida: `ERROR` y no despliega; la siguiente ejecución no insiste; `--forzar` la repite y despliega;
  - Easypanel rechaza la petición (`POST` y `GET`): `ERROR`;
  - la versión nueva no arranca: `ERROR` al agotar la espera;
  - GitHub no responde: `ERROR`, sin copia;
  - dos ejecuciones a la vez: la segunda sale sin hacer nada y la primera despliega una sola vez.
- Paso «Adelantar la rama produccion» ensayado con un repositorio local: la crea, no la mueve con un cambio solo de documentación, la adelanta con uno de código y no retrocede con un commit anterior.
- Tests de Maven en Windows y en un contenedor Linux limpio con Java 21, como en GitHub: 409 en verde en los dos.
- El `mvnw` para Linux del repositorio no arranca (falta el `maven-wrapper.jar`, que `.gitignore` excluye): el workflow usa el Maven que trae GitHub.

- 18/12/2026, PR 31 en GitHub: tests en verde y el paso `produccion` omitido, como corresponde a una PR. Tras fusionar en `main`, tests en verde y rama `produccion` creada en `616932f`. No ha hecho falta cambiar los permisos de Actions.
- 19/12/2026, en el VPS: Easypanel construye desde `produccion`; script y configuración instalados.
  - Primera ejecución: `INICIO: se toma 616932f como versión desplegada`.
  - `--forzar`: copia (548.468 bytes), petición aceptada por Easypanel y `OK: 616932f en marcha en 197 s`.
  - Queda probada toda la cadena real: dirección de despliegue, detección del contenedor nuevo y respuesta de salud.
  - Programado en `/etc/cron.d/checktrans-despliegue` cada 5 minutos.

### Pendiente

- Un primer cambio pequeño que llegue solo.
- Una PR de prueba con un test roto: sale en rojo y `produccion` no se mueve.

## Actualizaciones del servidor

### 17/12/2026: fases H e I

De la versión con 11 migraciones a `main` (`67cf31c`), con informes, indicadores y API completa.

- Ensayo previo en el equipo, con la copia de ese día y la imagen de producción: se aplican `V12` a `V15`, arranca en 14 segundos y se conservan 1 plantilla, 1 lista, 3 ejecuciones, 3 fotos y 2 usuarios. Las tres ejecuciones generan su PDF y no hay errores en el registro.
- En el servidor, la propietaria hizo la copia con `checktrans-copia`, pulsó **Deploy** y confirmó que todo está bien: menú, datos, PDF, Excel, indicadores y consulta por la API.
