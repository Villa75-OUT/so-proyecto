# Retroalimentacion

Esto lo llena tu asesor despues de cada revision de avances (semanas 9, 14 y
17). Lo ves haciendo un `git pull` normal de tu repositorio. No lo edites:
crece con una seccion nueva en cada revision, las anteriores no se borran.

Los niveles son los de la rubrica de `evaluacion/practicas`: **Excelente**,
**Bueno**, **Suficiente**, **Insuficiente**.

---

### Nota rapida (2026-09-07)
Bloques de la semana 1 entregados con el formato correcto y sin nada que corregir. Vas bien, sigue asi.

### Nota rapida semana 3 (2026-09-07)
De las bitacoras mas completas de la semana: el bloque 1 y el bloque 2 no solo responden lo que se pide, sino que explican el por que con detalle (la analogia de "cerrar un libro sin marcar la pagina" para el cambio de contexto, y la explicacion completa de huerfano vs zombi al quitar el `waitFor()`). Sigue asi.

### Nota rapida semana 4 (2026-09-21)
Semana muy completa (bloque 1, 2, extra y proyecto), con una comparacion de pool contra hilo por pedido bien razonada, y anotaste con honestidad que la formula la buscaste. Dos correcciones: (1) tu recorrido de estados describe pasos de la aplicacion (escuchando, validando, generando ticket), y lo que se pedia son los estados del hilo en el SO: Listo, Ejecutando y Bloqueado, con la causa de cada transicion. (2) En tus pedidos usas coma (`2,ibuprofeno,1`), pero el formato acordado desde la semana 3 es `ID;PRODUCTO;CANTIDAD`; ese formato queda fijo porque el generador y las semanas siguientes dependen de el. Ademas, tus corridas del contador las hiciste con 5 pedidos; la actividad pedia 1000 con `Thread.sleep(1)`.
