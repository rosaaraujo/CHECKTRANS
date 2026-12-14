# Fase F: cambios de diseño

## Seguimiento

| Punto | Descripción | Estado | Fecha | Tests | Notas |
|---|---|---|---|---|---|
| F1 | Ejecución e inspección en móvil | Hecho | 14/12/2026 | 245 en verde; probado en el navegador a 375, 390 y 1280 px | Sin cambios de base de datos; falta probarlo en un móvil real |
| F2 | Constructor visual de plantillas y listas | Pendiente | | | |
| F3 | Edición en el constructor | Pendiente | | | |
| F4 | Colores e iconos | Pendiente | | | |

## F1: ejecución e inspección en móvil

### Cómo se ve hoy

Medido el 14/12/2026 como inspector, en una pantalla de 375 px de ancho (algo más estrecha que un móvil de 6,1 pulgadas), con la lista de ejemplo.

- No hay desplazamiento horizontal y las tablas ya se convierten en tarjetas.
- Antes del formulario están los datos de la ejecución y la tabla de inspecciones, a cuatro datos por inspección: en la segunda inspección el formulario empieza casi dos pantallas más abajo.
- "Guardar" y "Completar" solo están al final: en esa inspección, a más de cuatro pantallas del principio.
- Cada item ocupa una tarjeta alta, con los rótulos "#", "Descripción", "Valoración" y "Observaciones" repetidos.
- Los campos miden 38 px de alto y los botones SI / NO / NA 31 px, por debajo de los 44 px recomendados para el dedo.

### Qué cambia

Solo por debajo de 768 px. En el ordenador las pantallas se ven como ahora.

- **Resumen compacto:** las inspecciones en una lista de una línea cada una (código, nombre y estado), plegada; la cabecera de la ejecución, reducida.
- **Ir a la inspección actual:** al abrir la ejecución, la pantalla baja sola hasta el formulario.
- **Acciones a mano:** "Guardar" y "Completar" fijos en la parte de abajo.
- **Items compactos:** número y descripción en una línea, respuesta debajo a todo el ancho, y observaciones plegadas hasta que se quieran escribir.
- **Controles grandes:** campos, desplegables y botones de al menos 44 px.
- **Listado de ejecuciones:** filtros plegados y tarjetas más cortas.

### Código

HTML de `execution/detail.html` y `execution/list.html`, `app.css` y un poco de JavaScript. Sin cambios en servicios ni en la base de datos.

### Fuera de F1

Funcionar sin conexión, fotos, instalar la aplicación en el móvil y las pantallas de plantillas, listas y usuarios.

### Tests y comprobación

Los tests de las pantallas comprueban que el formulario conserva sus campos y acciones. El diseño se comprueba en el navegador a 375 y 390 px, midiendo que no haya desplazamiento horizontal, el alto de los controles y que los botones estén visibles; falta probarlo en un móvil real.

### Notas de la implementación

- En móvil, los avisos de guardado y de error se muestran flotando arriba, para verlos sin salir del formulario.
- Las observaciones de un item que ya tiene texto aparecen abiertas.
- Los botones quedan fijos abajo mientras el formulario está en pantalla.

### Ajuste: entrada del inspector

Pedido el 14/12/2026 al probar F1: el inspector ve al entrar las listas que puede ejecutar y pulsa "Ejecutar" sin bajar.

- Para el rol `INSPECTOR`, "Listas" muestra una tarjeta por lista con nombre, código y el botón; si hay una ejecución en curso, el botón dice "Continuar".
- La búsqueda queda plegada en el móvil. Tocar el nombre abre el detalle.
- Ve todas las listas: asignar listas a inspectores es una fase posterior.
- Los demás roles ven el listado como antes.

### Ajuste: continuar o empezar de nuevo

Pedido el 14/12/2026: con una ejecución a medias, poder completarla o hacer una nueva desde el inicio.

- En "Listas disponibles" y en el detalle de la lista aparecen "Continuar" (o "Ejecutar Lista") y "Nueva desde el inicio", que pide confirmación.
- La ejecución anterior se conserva en curso y se puede abrir desde "Ejecuciones". "Continuar" abre siempre la más reciente.
- La nueva usa la versión actual de la lista.

## Comprobaciones

F1, 14/12/2026, como inspector con la lista de ejemplo:

- A 375 y 390 px no hay desplazamiento horizontal; campos y botones miden 44 px o más.
- Al abrir la ejecución se ve directamente la inspección actual, con "Guardar" y "Completar" abajo.
- Guardar, añadir una observación y completar funcionan.
- A 1280 px las pantallas se ven como antes.
- El inspector entra en "Listas disponibles": a 375 px se ven cuatro botones sin bajar, y "Ejecutar" abre directamente la inspección.
- Con una ejecución en curso, "Nueva desde el inicio" confirma y abre otra; la anterior sigue en curso.
