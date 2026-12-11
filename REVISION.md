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

### Nota rapida semana 5 (2026-09-21)
Dos cosas. (1) Bloque 1: escribiste la seccion critica en pseudocodigo (con `guardarEnBaseDeDatos` y `abrirBarrera`, en un bloque `javascript`); se pide el fragmento real de tu `vender` en `GestorInventario.java`, con donde empieza y donde termina. (2) Bloque 2: tu bitacora dice existencia final 9 en las cinco corridas (y en el analisis que la corrida 2 termino en -5), pero `evidencias/carrera.txt` trae las cinco `true` con existencia final 0, y el `Thread.sleep(1)` esta comentado en tu `GestorInventario.java`. La evidencia tiene que respaldar la tabla: descomenta el `sleep`, corre de nuevo las cinco, guardalas en `carrera.txt` y actualiza la tabla y el analisis con esos numeros. La corrida sin `sleep` guardala en otro archivo.

## Revision 1 (semana 9)

| Instrumento | Peso | Nivel |
|---|---|---|
| Evidencias | 50% | Suficiente |
| BITACORA.md | 30% | Bueno |
| Preguntas | 20% | Excelente |

### Evidencias

Catálogo de 9 productos, carrera demostrada y resuelta. El hueco es el
interbloqueo: `evidencias/deadlock.txt` solo trae un mensaje de error de
`jstack` ("More than one non-option argument... Use jhsdb jstack instead"),
sin el ciclo real. Aparte de esta revisión: el archivo `<codigo>.csv` de
autoevaluación entre pares que subió a este repositorio está vacío (0
líneas), así que cuenta como no entregado para el 10% del integrador (ver
bloque del equipo 8).

### BITACORA.md

Las 8 semanas completas (548 líneas), bien organizadas.

### Preguntas

Las dos excelentes: define bien condición de carrera y explica qué pasa con
el servidor si se cierra la terminal desde la que se lanzó.

### Para la siguiente revisión

Repetir la prueba de interbloqueo usando `jstack` directamente (sin el flag
que causó el error) y guardar la salida con el ciclo completo. Llenar el
archivo de autoevaluación de pares, que subió vacío.

## Revision 2 (semana 14)

| Instrumento | Peso | Nivel |
|---|---|---|
| Evidencias | 50% | Bueno |
| BITACORA.md | 30% | Bueno |
| Preguntas | 20% | Excelente |

### Evidencias

Semanas 10, 11 y 12 completas y el servidor corre con buffer RECHAZAR y contadores. Las
decisiones están medidas: SJF baja la espera de 2090.88 a 1320.88 ms, BLOQUEAR tarda 40.6 s
contra 5.7 s de RECHAZAR. De la semana 13 solo está el bloque 1 en la bitácora: no hay
recibos, `pedidos.log` queda con una línea y no hay `strace.txt`.

### BITACORA.md

Semanas 10 a 12 con tablas llenas y buena explicación. En la tabla del buffer de la semana 12
la fila "Sin límite" quedó con `[PEGA AQUÍ]` en tres columnas. La 13 tiene el bloque 1 (log
vacío, descriptores, decisión de buffering) pero no el 2.

### Preguntas

- S11-02 (qué es una página y su tamaño en Linux): correcta.
- S12-07 (tu servidor desapareció sin dejar log, qué revisas y en qué orden): correcta.

### Calificacion final

| Rubro | Peso | Calificación |
|---|---|---|
| **Prácticas** | **35%** | **85.98** |
| Revisión 1 (semana 9) | 33% | 74.00 |
| Revisión 1: evidencias | 50% | 60.00 (Suficiente) |
| Revisión 1: bitácora | 30% | 80.00 (Bueno) |
| Revisión 1: preguntas | 20% | 100.00 (Excelente) |
| Revisión 2 (semana 14) | 34% | 84.00 |
| Revisión 2: evidencias | 50% | 80.00 (Bueno) |
| Revisión 2: bitácora | 30% | 80.00 (Bueno) |
| Revisión 2: preguntas | 20% | 100.00 (Excelente) |
| Revisión 3 (semana 17) | 33% | 100.00 |
| **Proyecto integrador** | **50%** | **89.86** |
| Revisión 1 (semana 9) | 33% | 29.00 |
| Revisión 1: evidencias del equipo | 45% | 0.00 (Insuficiente) |
| Revisión 1: bitácora del equipo | 25% | 0.00 (Insuficiente) |
| Revisión 1: tus preguntas | 20% | 100.00 (Excelente) |
| Revisión 1: autoevaluación de tus compañeros | 10% | 90.00 |
| Revisión 2 (semana 14) | 34% | 80.00 |
| Revisión 2: evidencias del equipo | 45% | 80.00 (Bueno) |
| Revisión 2: bitácora del equipo | 25% | 60.00 (Suficiente) |
| Revisión 2: tus preguntas | 20% | 100.00 (Excelente) |
| Revisión 2: autoevaluación de tus compañeros | 10% | 90.00 |
| Revisión 3 (semana 17) | 33% | 100.00 |
| Asistencia | 10% | 100.00 |
| Actividades integradoras | 5% | 100.00 |
| **Final** | | **90.02** |

```
Prácticas  = 0.33 * Revisión 1 + 0.34 * Revisión 2 + 0.33 * Revisión 3
           = 0.33 * 74.00 + 0.34 * 84.00 + 0.33 * 100.00 = 85.98

Integrador = la mayor de estas dos:
  con las 3 revisiones: 0.33 * 29.00 + 0.34 * 80.00 + 0.33 * 100.00 = 69.77
  sin la revisión 1:    (0.34 * 80.00 + 0.33 * 100.00) / 0.67 = 89.86
           = 89.86

Final = 0.35 * Prácticas + 0.50 * Proyecto integrador
      + 0.10 * Asistencia + 0.05 * Actividades integradoras

Final = 0.35 * 85.98 + 0.50 * 89.86 + 0.10 * 100.00 + 0.05 * 100.00
      = 90.02
```

En el integrador, las preguntas que cuentan son las tuyas (las mismas de tus prácticas), no las de tus compañeros. Y se toma la mejor de las dos opciones: con la revisión 1 o sin ella.
