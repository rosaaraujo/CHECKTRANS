# Fase G: despliegue en OVH con Easypanel

Guía de instalación: `docs/despliegue.md`. No se publica nada en G1.

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| G1 | Configuración de producción: variables, contraseñas y zona horaria | Hecho | 14/12/2026 | 280 en verde | Probado con la imagen en contenedores aparte |
| G2 | Base de datos y aplicación en Easypanel, con traspaso de datos | Hecho | 15/12/2026 | Sin cambios de código | Base vacía; en marcha sin dominio |
| G3 | Dominio y HTTPS | Hecho | 15/12/2026 | Sin cambios de código | Subdominio de Easypanel con HTTPS; puerto de destino 8080 |
| G4 | Copias de seguridad y prueba de restauración | Pendiente | | | |
| G5 | Despliegue automático desde `main` | Pendiente | | | |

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
