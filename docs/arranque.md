# Arranque de CHECKTRANS

## Qué es Docker

Docker permite arrancar programas en "cajas" aisladas que ya traen dentro todo lo que necesitan. Así no hace falta instalar PostgreSQL ni configurar nada en el ordenador.

| Término | Qué es | Comparación |
|---|---|---|
| **Imagen** | La plantilla de una caja, con el programa listo | Una receta ya preparada |
| **Contenedor** | Una caja en marcha, creada desde una imagen | El plato servido |
| **Volumen** | Un almacén fuera de la caja, donde se guardan los datos | El disco duro |
| **Docker Compose** | Un fichero que dice qué cajas arrancar y cómo se conectan | El menú completo |

El proyecto tiene dos cajas, descritas en `docker-compose.yml`:

- **db:** la base de datos PostgreSQL.
- **app:** la aplicación, construida siguiendo las instrucciones del `Dockerfile`.

## Arrancar con Docker (datos que se conservan)

1. Abrir **Docker Desktop** y esperar a que esté en marcha.
2. Desde la carpeta del proyecto:

```powershell
docker compose up --build
```

3. Abrir http://localhost:8080.

Docker prepara la aplicación, enciende la base de datos, espera a que esté lista y después enciende la aplicación. Si la base está vacía, Flyway crea las tablas. La primera vez tarda más porque descarga las imágenes.

## Parar

Pulsar `Ctrl+C` y después:

```powershell
docker compose down
```

Los datos se conservan para el siguiente arranque.

## Borrar todos los datos

```powershell
docker compose down -v
```

**Cuidado:** la `-v` borra el volumen, es decir, **los datos se pierden para siempre**.

## Arrancar sin Docker (para pruebas)

Usa una base de datos en memoria: **los datos se pierden al parar** la aplicación.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Abrir http://localhost:8080 y parar con `Ctrl+C`.
