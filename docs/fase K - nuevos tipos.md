# Fase K: nuevos tipos de items y cabeceras

Añade tres tipos de item (hora, marcado y firma) y dos de cabecera (cliente y logo) a las plantillas y las listas. Mismo ciclo de trabajo: cada punto se explica aquí con detalle cuando se pide y se implementa cuando se confirma.

## Seguimiento

| Tarea | Contenido | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| K1 | Items de tipo hora | Pendiente | | | |
| K2 | Items de tipo marcado | Pendiente | | | |
| K3 | Items de tipo firma | Pendiente | | | |
| K4 | Cabeceras de tipo cliente | Pendiente | | | |
| K5 | Cabeceras de tipo logo | Pendiente | | | |

Van de menor a mayor dificultad, y los items antes que las cabeceras. Cada punto queda terminado y utilizable por sí solo.

## Qué incluye cada punto

- Crear y modificar, tanto en el editor clásico como en el constructor visual, en plantillas y en listas.
- La lista hereda el tipo de su plantilla.
- Rellenarlo al ejecutar, también en el móvil, y verlo en la inspección completada.
- Si es obligatorio, no se puede completar la inspección sin él. En el logo no se aplica.
- JSON de importación, `GET /api/verEjecucion` y el resto de la API (Fase I).
- PDF básico (H2), PDF avanzado (H3) y Excel (H4) de la ejecución, que se hacen antes, en la Fase H, sin estos tipos.
- Tests y, si cambia la base de datos, su script Flyway.

## Punto de partida

- `ItemType` ya tiene `TIME` y `SIGNATURE`, y la base de datos los admite, pero no se ofrecen en ningún editor ni se pueden rellenar. El tipo marcado no existe.
- `ChecklistHeaderType` solo tiene texto, número, fecha y lista de opciones. Cliente y logo son nuevos.
- La firma puede seguir el modelo de las fotos (F5), que se guardan en la base de datos y entran en las copias de seguridad.

## Por decidir al explicar cada punto

- **K2:** si es una sola casilla (hecho o no hecho) o varias opciones de las que se marcan las que correspondan.
- **K3:** si se guarda también el nombre de quien firma.
- **K4:** si el cliente se escribe a mano o se elige de un listado de clientes guardado en la aplicación.
- **K5:** si el logo es el de la empresa o el del cliente, y si se sube al diseñar la plantilla o al ejecutar.

## Fuera de la fase

Los tipos nuevos en las características de los elementos.

## Comprobaciones
