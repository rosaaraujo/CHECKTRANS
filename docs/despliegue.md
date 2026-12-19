# Despliegue en un VPS de OVH con Easypanel

> **Condición para publicar (decisión del 13/12/2026):** la aplicación no se instala en el VPS hasta que sea segura y tenga inicio de sesión. La Fase E (inicio de sesión, roles y clave de la API) está completada; quedan los pasos de la Fase G, incluido HTTPS.

Easypanel clona el repositorio de GitHub y construye la imagen con el `Dockerfile` en el servidor, así que no hay que subir imágenes. No se usa `docker-compose.yml`, sino dos servicios: base de datos y aplicación.

Los nombres de botones y pestañas pueden variar según la versión de Easypanel; no se han comprobado en un panel real.

## 1. Previos

- Puertos 80 y 443 abiertos en OVH, y 3000 para el panel. El 5432 no se abre.
- Dominio (opcional): registro `A` hacia la IP del VPS. Sin dominio, Easypanel ofrece un subdominio propio.

## 2. Base de datos

En Easypanel: proyecto `checktrans` → **+ Service → Postgres**.

- Nombre `db`, imagen `postgres:16-alpine`.
- Contraseña larga y distinta de la local.
- Sin puerto publicado.
- Apuntar de la pestaña de credenciales: host interno, usuario, contraseña y base de datos. En la instalación del 15/12/2026: `checktrans_db`, `postgres` y `checktrans`.

## 3. (Opcional) Llevar los datos locales

Se hace antes de arrancar la aplicación por primera vez. Si se omite, Flyway crea la base vacía.

En el PC:

```powershell
docker exec checktrans-db pg_dump -U checktrans -Fc -f /tmp/checktrans.dump checktrans
```

```powershell
docker cp checktrans-db:/tmp/checktrans.dump .
```

```powershell
scp checktrans.dump usuario@IP_DEL_VPS:~
```

En el VPS (el nombre del contenedor se ve con `docker ps`):

```bash
docker cp checktrans.dump CONTENEDOR:/tmp/
docker exec CONTENEDOR pg_restore -U USUARIO -d BASEDATOS --no-owner /tmp/checktrans.dump
```

Si la base local es anterior a `V5`, al arrancar en el VPS se aplican las migraciones pendientes: `V3` borra listas y ejecuciones y `V4` borra ejecuciones. Las plantillas se conservan.

El fichero `checktrans.dump` contiene los datos: no añadirlo al repositorio y borrarlo después de restaurar.

## 4. Aplicación

**+ Service → App**, nombre `app`.

- **Source:** GitHub, `rosaaraujo/CHECKTRANS`, rama `main`, ruta `/`. El repositorio es público; si pasa a privado, hace falta una clave SSH de despliegue o un token de GitHub.
- **Build:** Dockerfile.
- **Environment:**

  ```
  SPRING_PROFILES_ACTIVE=prod
  SPRING_DATASOURCE_URL=jdbc:postgresql://HOST_INTERNO:5432/BASEDATOS
  SPRING_DATASOURCE_USERNAME=USUARIO
  SPRING_DATASOURCE_PASSWORD=CONTRASEÑA
  CHECKTRANS_ADMIN_USERNAME=USUARIO_ADMINISTRADOR
  CHECKTRANS_ADMIN_PASSWORD=CONTRASEÑA_DE_8_O_MAS
  CHECKTRANS_API_KEY=CLAVE_ALEATORIA_DE_32_O_MAS
  TZ=Europe/Madrid
  JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75
  ```

  La lista de variables está también en `.env.example`. Con el perfil `prod`, si falta la dirección, el usuario o la contraseña de la base, la aplicación no arranca y el registro dice cuál. La cookie de sesión solo viaja por HTTPS, así que no se puede iniciar sesión por `http://`.

  La imagen ya usa la hora de Madrid; `TZ` solo hace falta para cambiarla. No se monta ningún certificado: el HTTPS lo pone Easypanel.
- No activar Basic Auth: la aplicación tiene su propio inicio de sesión, y bloquearía la API.
- **Domains:** Easypanel crea un subdominio `.easypanel.host`; editarlo y poner el destino en protocolo `HTTP` y puerto `8080` (por defecto viene el 80), con HTTPS activado en el dominio (Let's Encrypt).
- **Deploy.** La primera construcción descarga las dependencias de Maven y tarda varios minutos.

## 5. Actualizaciones y copias

- Para actualizar: fusionar en `main`. Si pasan los tests en GitHub, se adelanta la rama `produccion` y el VPS la despliega solo tras una copia (ver "Despliegue automático"). El botón **Deploy** sigue funcionando.
- Copia diaria de la base: `scripts/copia-diaria.sh`, instalado en el VPS como `/usr/local/bin/checktrans-copia` y lanzado por `/etc/cron.d/checktrans-copia` a las 02:00 UTC. Conserva 14 copias y anota el resultado en `/var/log/checktrans-copia.log`:

  ```
  0 2 * * * root /usr/local/bin/checktrans-copia >> /var/log/checktrans-copia.log 2>&1
  ```

- La copia programada de Easypanel no se ejecuta en esta instalación (16/12/2026); solo funciona la manual.
- Antes de cada actualización que traiga migraciones, hacer una copia con `sudo /usr/local/bin/checktrans-copia`.
- Las copias quedan en el disco del VPS (`/etc/easypanel/backups/checktrans/db/`) y se pierden con él: hace falta otra fuera.
- Las variables del servicio `app` no van en la copia: guardarlas en un gestor de contraseñas.

### Despliegue automático

1. **GitHub.** El workflow `.github/workflows/tests.yml` pasa los tests en cada PR y en cada cambio de `main`. Si pasan en `main`, adelanta la rama `produccion`, salvo que solo cambien `docs/`, `scripts/`, `.github/` o archivos `.md` de la raíz. Comprobar en la pestaña **Actions** que sale en verde y que existe la rama `produccion`. Si el paso «Adelantar la rama produccion» falla por permisos: **Settings → Actions → General → Workflow permissions → Read and write permissions**.
2. **Easypanel**, servicio `app`:
   - **Source:** rama `produccion` en vez de `main`, y guardar.
   - **Deployments:** copiar la dirección de **Deployment Trigger**. Lleva un código secreto: no se guarda en el repositorio ni se comparte.
3. **VPS**, con `sudo`:

   ```
   curl -fsSL https://raw.githubusercontent.com/rosaaraujo/CHECKTRANS/main/scripts/despliegue-vps.sh -o /tmp/despliegue-vps.sh
   install -m 755 /tmp/despliegue-vps.sh /usr/local/bin/checktrans-despliegue
   mkdir -p /etc/checktrans
   install -m 600 /dev/null /etc/checktrans/despliegue.conf
   nano /etc/checktrans/despliegue.conf
   ```

   Contenido de `/etc/checktrans/despliegue.conf`, con los valores entre comillas simples:

   ```
   URL_DESPLIEGUE='dirección del Deployment Trigger'
   URL_SALUD='https://dominio-de-la-aplicacion/actuator/health'
   SERVICIO_APP='checktrans_app'
   ```

   `SERVICIO_APP` es el principio del nombre del contenedor de la aplicación: `docker ps --format '{{.Names}}' | grep '^checktrans_'`.
4. **Primera ejecución a mano**, `sudo checktrans-despliegue`: anota `INICIO` y toma la versión de `produccion` como desplegada, sin desplegar.
5. **Programarlo cada 5 minutos** en `/etc/cron.d/checktrans-despliegue`:

   ```
   */5 * * * * root /usr/local/bin/checktrans-despliegue >> /var/log/checktrans-despliegue.log 2>&1
   ```

Funcionamiento:

- Sin cambios en `produccion` no hace nada ni escribe en el registro.
- Con cambios: `NUEVA`, copia con `checktrans-copia`, petición a Easypanel (`DESPLIEGUE`) y espera de hasta 20 minutos a que haya un contenedor nuevo y `URL_SALUD` responda `UP` (`OK`).
- Si falla la copia, la petición o el arranque, anota `ERROR` y no lo reintenta con esa versión. `sudo checktrans-despliegue --forzar` repite el despliegue de la versión actual, con su copia.
- Si GitHub no responde, anota `ERROR` en cada intento hasta que vuelva.
- Para pausarlo, comentar la línea de `/etc/cron.d/checktrans-despliegue`.
- Consultar: `tail -n 20 /var/log/checktrans-despliegue.log`.

### Copia diaria en un equipo con Windows

1. Crear una clave solo para las copias:

   ```powershell
   ssh-keygen -t ed25519 -N '""' -C checktrans-copias -f "$HOME\.ssh\checktrans_copias"
   ```

2. En el VPS, añadir a `~/.ssh/authorized_keys` una línea que limite la clave a entregar la última copia, cambiando `CLAVE_PUBLICA` por el contenido de `checktrans_copias.pub`:

   ```
   restrict,command="cat \"$(ls /etc/easypanel/backups/checktrans/db/*.sql.gz | tail -n 1)\"" CLAVE_PUBLICA
   ```

3. Copiar `scripts/copia-vps.ps1` a `%USERPROFILE%\checktrans-copias` y programarlo cada día con el Programador de tareas de Windows:

   ```
   powershell.exe -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "RUTA\copia-vps.ps1" -Servidor IP_DEL_VPS
   ```

El resultado de cada día queda en `registro.txt`: `OK`, `AVISO` (el VPS no tiene una copia nueva) o `ERROR`. Se conservan 30 copias (`-Conservar`). El equipo tiene que haberse conectado antes al VPS por `ssh` para reconocerlo.

### Restaurar una copia

Sustituye todos los datos actuales por los de la copia. El archivo se llama `.sql.gz`, pero se restaura con `pg_restore`, no con `psql`. El comando está probado en un Postgres 16 aparte, no en el VPS.

1. Lanzar una copia del estado actual, por si hay que volver atrás.
2. Parar el servicio `app` en Easypanel.
3. En el VPS, cambiando `ARCHIVO` por el nombre de la copia:

   ```bash
   sudo zcat "/etc/easypanel/backups/checktrans/db/ARCHIVO" | sudo docker exec -i "$(sudo docker ps -qf name=checktrans_db)" pg_restore -U postgres -d checktrans --clean --if-exists --no-owner --single-transaction
   ```

   Si algo falla, no se aplica ningún cambio.
4. Arrancar `app` y comprobar el inicio de sesión y los datos.

La copia contiene los usuarios con sus contraseñas cifradas: no añadirla al repositorio ni compartirla.

## 6. Comprobaciones

- El registro de la aplicación muestra las migraciones de Flyway y `Started`.
- `https://DOMINIO` muestra la página de inicio de sesión de CHECKTRANS y deja entrar con el administrador.
- Crear plantilla, lista e inspección, y comprobar que la hora es la local.
- Volver a desplegar y comprobar que los datos siguen.

## Referencias

- [Easypanel: App Service](https://easypanel.io/docs/services/app)
- [Easypanel: certificados SSL](https://easypanel.io/docs/guides/custom-ssl)
