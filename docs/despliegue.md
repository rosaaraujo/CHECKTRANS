# Despliegue en un VPS de OVH con Easypanel

> **No publicar todavía.** La aplicación no se instala en el VPS hasta que sea segura y tenga inicio de sesión (decisión del 13/12/2026, Fase E pendiente). Sin él, cualquiera con la dirección puede ver, modificar y borrar datos. El Basic Auth de Easypanel es una protección adicional, no un sustituto del login.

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
- Apuntar de la pestaña de credenciales: host interno, usuario, contraseña y base de datos.

## 3. (Opcional) Llevar los datos locales

Se hace antes de arrancar la aplicación por primera vez. Si se omite, Flyway (`V1` a `V6`) crea la base vacía.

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
  SPRING_DATASOURCE_URL=jdbc:postgresql://HOST_INTERNO:5432/BASEDATOS
  SPRING_DATASOURCE_USERNAME=USUARIO
  SPRING_DATASOURCE_PASSWORD=CONTRASEÑA
  CHECKTRANS_ADMIN_USERNAME=USUARIO_ADMINISTRADOR
  CHECKTRANS_ADMIN_PASSWORD=CONTRASEÑA_DE_8_O_MAS
  CHECKTRANS_API_KEY=CLAVE_ALEATORIA_DE_32_O_MAS
  TZ=Europe/Madrid
  JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75
  ```

  `TZ` es necesaria: sin ella las fechas de las inspecciones salen en hora UTC.
- **Security:** activar Basic Auth antes de publicar el dominio.
- **Domains:** dominio, puerto de destino `8080`, HTTPS (Let's Encrypt).
- **Deploy.** La primera construcción descarga las dependencias de Maven y tarda varios minutos.

## 5. Actualizaciones y copias

- Para actualizar: push a `main` y **Deploy**, o activar el despliegue automático.
- Copia periódica de la base con `pg_dump` (o la opción de copias del servicio Postgres), guardada fuera del VPS. Hacer una antes de cada actualización que traiga migraciones.

## 6. Comprobaciones

- El registro de la aplicación muestra las migraciones de Flyway y `Started`.
- `https://DOMINIO` pide usuario y contraseña y después muestra CHECKTRANS.
- Crear plantilla, lista e inspección, y comprobar que la hora es la local.
- Volver a desplegar y comprobar que los datos siguen.

## Referencias

- [Easypanel: App Service](https://easypanel.io/docs/services/app)
- [Easypanel: certificados SSL](https://easypanel.io/docs/guides/custom-ssl)
