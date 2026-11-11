# Bitácora del proyecto

> Registro de actividades, evidencias, resultados y reflexiones del proyecto de sistemas.

## Índice

- [Semana 1 — Encuadre y configuración del entorno](#semana-1-encuadre-y-configuracion-del-entorno)
- [Semana 2 — Procesos y arquitectura del sistema](#semana-2-procesos-y-arquitectura-del-sistema)
- [Semana 3 — Contenedores y gestión de memoria](#semana-3-contenedores-y-gestion-de-memoria)
- [Semana 4 — Hilos y concurrencia](#semana-4-hilos-y-concurrencia)
- [Semana 5 — Condición de carrera](#semana-5-condicion-de-carrera)
- [Semana 6 — Exclusión mutua, espera activa y semáforos](#semana-6-exclusion-mutua-espera-activa-y-semaforos)
- [Semana 7 — Interbloqueo y apagado del servidor](#semana-7-interbloqueo-y-apagado-del-servidor)

## Semana 1 — Encuadre y configuración del entorno

### Encuadre y configuración del entorno (U1)

Se instala WSL con mediano exito y se instala JAVA

### Linux y el primer proceso (U1)

| PID | PPID | STAT | Qué creo que es y por qué está en ese estado |
|:---:|:----:|:----:|----------------------------------------------|
| 250 | 1 | Ss | Es una instancia secundaria de init. Está en estado durmiente (`S`) porque esta espenado iniciar algo|
| 251 | 250 | S | Es la shell de bash del usuario. y esta durmiendo (`S`) esperando la entrada del usuario (teclado/comandos en la terminal). |
| 4 | 1 | Sl | Es el servicio de sistema de archivos `plan9`. Está durmiente (`S`) esperando alguna peticion y corre en varios hilos |

#### Datos del Proceso (`ps`)

    PID  PPID STAT %CPU %MEM      ELAPSED CMD
   1801  1274 Sl    1.0  0.5        00:27 java ServidorPedidos

**1. Identificadores del Proceso (PID, PPID y Proceso Padre)**

PID : 1801

Identificador único asignado por el kernel al proceso ServidorPedidos.

PPID: 1274

Identificador del proceso creador/padre.

Quién es el padre:

Corresponde al shell interactivo (por ejemplo, bash o zsh) o la sesión de terminal desde la cual se ejecutó la orden java ServidorPedidos.

**2. Estado del Proceso (STAT: Sl)**

El proceso se encuentra en estado Sl:

S (Interruptible Sleep / Reposo interrumpible):
El proceso se encuentra en espera de un temporizador o evento externo. Está en este estado debido a la instrucción Thread.sleep(5000), la cual suspende el hilo y cede voluntariamente la CPU al planificador del sistema operativo (evitando mantenerse en estado R / Running mediante espera activa).

l (Multi-threaded):
Indica que el proceso cuenta con múltiples hilos creados y gestionados por la Máquina Virtual de Java

**3. Uso de CPU (%CPU: 1.0%)**

Uso reportado: 1.0%

#### Preguntas sobre la raíz del árbol:

**1. ¿El proceso con PID 1, quién es y qué PPID tiene? (Explica qué significa el número en su columna PPID):**
El proceso con PID 1 es `/init`. Su **PPID es 0**, lo cual significa que no tiene un proceso padre en el espacio de usuario; el número `0` representa directamente al núcleo o kernel del sistema operativo.

**2. ¿Por qué ese proceso es el único que no pudo ser creado por otro proceso?**
Durante la cadena de arranque, el hardware ejecuta el gestor de arranque, el cual carga e inicializa el kernel en la memoria RAM. Al finalizar su propia configuración, el kernel monta el sistema de archivos raíz y crea manualmente el proceso con PID 1 en espacio de usuario. Al no existir ningún otro proceso previo en ejecución, no pudo ser creado mediante una llamada `fork()` estándar de otro proceso.

---

## Semana 2 — Procesos y arquitectura del sistema

### Avance del proyecto — Semana 2

Dominio: Estacionamiento

Que se pide?: Solicitud para un cajon disponible y se Obtiene la informacion de cajones libres

Porque no puede tocar el disco?: No puede dejar que cualquiera toque el disco para evitar la corrupcion de datos del mismo y que no choque por accesos simultaneos
el unico que puede hacer esto es la interfaz que recibe las solicitudes, valida si son correctas y gestiona los Datos

#### Capas del Sistema

1. Presentacion: Pantalla de la entrada del estacionamiento donde se pide un boleto de acceso.
2. Aplicacion: Revisa los espacios dispoibles, verifica si existe, genera el boleto y guarda el acceso.
3. DB: Almacena los vehiculos ingresados y el tiempo de vida de cada boleto.

#### Mapa del servidor

|Unidad|Que hara el servidor|Que se rompe en el SO si no funciona|
|------|--------------------|------------------------------------|
|U1    |Inicia el servicio base para gestionar las entradas y salidas del estacionamiento|El sistema nunca arranca y no se registra a ningun usuario|
|U2    |Atiende los accesos y lleva un registro de los cajones de estacionamiento|el sistema falla y dos Autos intentan usar el mismo cajon, generando una sobreventa|
|U3    |Mantiene en ram el estado de los estacionamientos para responder mas rapidamente|Cuellos de botella al intentar acceder a la base de datos desde el almacenamiento lento|
|U4    |Se comunica con impresoras de boletos y Plumas de acceso | Los conductores no tienen acceso a los boletos y las plumas nunca se abren|
|U5    |Guarda en disco el registro permanente de vehiculos y boletos vendidos|Si el sistema se apaga se pierde el registro de lo que se encuentra dentro y el dinero generadoe n ese dia|
|U6    |Escucha y procesa los pagos de redes remotas como apps en los celulares de los clientes|Quedan incomunicadas las cajas de cobro y los accesos ya pagados no se pueden acceder|

---

## Semana 3 — Contenedores y gestión de memoria

### Contenedores y concepto de proceso (U1-U2)

| Campo | Qué es | Valor |
| :--- | :--- | :--- |
| **Name** | El nombre del ejecutable. Ojo: no dice `ServidorPedidos` | `java` |
| **State** | El mismo estado que viste en `ps`, pero con su nombre completo | `S (sleeping)` |
| **Pid / PPid** | Los que ya conoces | `118` / `30` |
| **Threads** | Cuántos hilos tiene. Te va a sorprender el número | `18` |
| **VmSize** | Memoria virtual que pidió | `4857256 kB` |
| **VmRSS** | Memoria física que de verdad está ocupando | `40308 kB` |

**¿Qué es el cambio de contexto y por qué el descriptor de proceso tiene que guardar los registros del CPU?**

El cambio de contexto es el momento en que el SO le quita el CPU a un proceso para dárselo a otro. Como el CPU solo puede ejecutar una instrucción a la vez, el SO reparte el tiempo entre todos los procesos activos, deteniéndolos y reanudándolos y asi parece que todos andan funcionando "al mismo tiempo".

El problema es que un proceso no se detiene en un punto limpio: se detiene a media instrucción, con valores específicos en cada registro del CPU. Si el SO no guardara exactamente ese estado antes de quitarle el CPU, al reanudarlo más tarde el proceso no sabría en qué paso iba ni con qué datos estaba trabajando: sería como cerrar un libro sin marcar la página. Por eso el descriptor guarda una copia exacta de los registros: para poder restaurarlos y que el proceso continúe como si nunca lo hubieran interrumpido.

| Pregunta | Qué respondería mi servidor |
|---|---|
| ¿Qué PID crees que tienes? | PID 1. Dentro de su namespace de PID no ve el resto de los procesos del host; el kernel le da una numeración propia que empieza desde 1, aunque afuera tenga otro PID real. |
| ¿Cuántos procesos hay en la máquina? | Solo se ve a sí mismo. Un `ps -ef` dentro del contenedor mostraría uno o muy pocos procesos, no los cientos que sí existen en el host. |
| ¿Qué pasa si pide 400 MB de memoria? | El cgroup se lo niega: como el límite es 256 MB, al intentar reservar más el kernel falla la asignación o lo mata, sin importar cuánta RAM libre tenga la máquina real. |

**El PID del padre y del hijo, y cómo se ve la relación entre los dos en tu evidencia**

En mi ejecución, el servidor (`ServidorPedidos`) arrancó con PID 1349, y al lanzar al hijo con `pb.start()`, el proceso `GeneradorPedidos` recibió el PID 1368. La relación padre-hijo se ve reflejada en el log del propio programa ("Lance un hijo con PID 1368" / "Yo soy el PID 1349, así que soy su padre"), y también quedaría reflejada en la columna PPID de `ps -ef`: el proceso 1368 debería mostrar 1349 como su PPID, confirmando que el kernel lo registró como hijo directo de mi servidor y no como un proceso independiente.

**Qué pasaría si quitara el `waitFor()`**

Si elimino `hijo.waitFor()`, el proceso padre ya no se detiene a esperar a que el hijo termine: sigue ejecutando el resto del código (el `while(true)` con los `Thread.sleep(5000)`) de inmediato, en paralelo con el hijo. Los dos procesos correrían de forma concurrente e independiente, sin que el padre tenga forma de saber cuándo ni con qué código de salida terminó el hijo. Esto también abre la puerta a que, si el padre termina antes de tiempo, el hijo podría quedar "huérfano" (reasignado a PID 1 / init) o, si termina y nadie llama a `wait()` sobre él, podría quedar como proceso zombi hasta que el padre finalmente lo consulte o termine.

**Por qué el hijo no puede modificar una variable de mi servidor**

Cada proceso tiene su propio espacio de direcciones: el SO le da a cada uno un mapa de memoria separado (pila, montón, datos, código) que empieza "en cero" desde su propia perspectiva, y garantiza que ningún proceso pueda leer ni escribir en el mapa de otro. Como `GeneradorPedidos` y `ServidorPedidos` son dos procesos distintos, el hijo no tiene ninguna referencia ni acceso a las variables que viven en la memoria del padre.

### Comparativa de Entornos (Contenedor vs Host)

| | PID del sleep | Cuántos procesos ve `ps -ef` |
|---|:---:|:---:|
| **Visto desde dentro del contenedor** | 14 | 3 (o 4 líneas contando el encabezado de `ps -ef \| wc -l`) |
| **Visto desde tu Ubuntu** | *38320* | 323 |

| Configuración | Hasta cuántos MB llegó | Qué mensaje salió | Quién lo mató |
| :--- | :---: | :--- | :--- |
| **Sin límite, con `-Xmx128m`** | ~62 MB | `java.lang.OutOfMemoryError: Java heap space` | La propia **JVM** |
| **En contenedor con `--memory=64m`** | ~107 MB | `Killed` | El **Kernel de Linux (OOM Killer)** |

---

## Semana 4 — Hilos y concurrencia

### Hilos: pedidos concurrentes (U2)

### Actividad previa a clase

**1. El recorrido de estados de tu servidor atendiendo un pedido**
Secuencia de estados de un hilo del servidor procesando el ingreso de un vehículo al estacionamiento:

* **Esperando conexión (Idle/Listening):** El hilo está a la escucha de solicitudes.
  * *Transición:* Se activa cuando la barrera o sensor detecta un vehículo e ingresa una petición HTTP para registrar la entrada.
* **Procesando / Validando (Processing):** El servidor lee los datos del auto (placa, hora de entrada, tipo de vehículo) y verifica si hay cajones disponibles.
  * *Transición:* Ocurre cuando se confirma la disponibilidad de un cajón e inicia el registro en memoria/base de datos.
* **Actualizando ocupación (Updating State):** Se incrementa el contador de ocupación total y se marca el cajón asignado como "ocupado" en el objeto global del estacionamiento.
  * *Transición:* Ocurre cuando el sistema confirma la actualización exitosa de la ocupación del estacionamiento.
* **Generando y Enviando Ticket (Responding):** El servidor genera el folio/ticket y responde con un código HTTP 200 OK para abrir la barrera.
  * *Transición:* Ocurre cuando se termina de transmitir la respuesta al cliente/barrera, devolviendo el hilo al estado disponible.

**2. Tabla de gestión de memoria e hilos**

| Cosa de mi servidor | Va en la pila o en el montón? | La comparten los hilos? |
| :--- | :--- | :--- |
| El objeto que guarda mi mapa/estado del estacionamiento | En el montón (Heap) | Sí |
| La variable local con la placa/ticket del auto que estoy atendiendo | En la pila (Stack) | No |
| El archivo de log abierto (donde se registran entradas/salidas) | En el montón (Heap) | Sí |

**3. Una predicción**
Si dos hilos atienden el ingreso de dos vehículos al mismo tiempo y ambos leen la misma variable de cajones disponibles (por ejemplo, si queda solo 1 cajón libre): ambos hilos leerán en su **pila local** que hay 1 lugar disponible. El hilo A asignará el lugar 1, y el hilo B, al no haberse enterado aún del cambio en el **heap compartido**, también asignará el mismo lugar 1. Ocurrirá una **condición de carrera** (*race condition*) provocando sobrecupo o una inconsistencia en el conteo de cajones.

### Antes de la clase:

**1. Hilos antes y durante la atención de pedidos**
* **Antes de recibir pedidos:** El servidor registraba **18 hilos** (`NLWP` = 18 en `ps -o pid,nlwp,stat,cmd -C java`).
* **Durante la atención de pedidos:** El número subió a **44 hilos** (`NLWP` = 44).
* **Explicación de la diferencia:** 
  * Los **18 hilos iniciales** provienen del entorno de ejecución de la Máquina Virtual de Java (JVM). Son hilos internos del sistema encargados de tareas de infraestructura como la recolección de basura (*Garbage Collector*), el compilador JIT, manejadores de señales y el hilo principal (`main`).
  * Los **26 hilos adicionales** (diferencia entre 44 y 18) corresponden exactamente a los hilos de trabajador (`pedido-1` hasta `pedido-26`) creados explícitamente por el código para atender las solicitudes de manera concurrente, tal como se observa en la captura de `top -H`.

**2. Evidencia de procesamiento traslapado/simultáneo en los logs**

 Recibido el pedido 1. Hilos vivos: 2
[04:55:37.847] Recibido el pedido 2. Hilos vivos: 3
[04:55:37.847] pedido-2 empieza a atender: 2,ibuprofeno,1
[04:55:37.848] Recibido el pedido 3. Hilos vivos: 4
[04:55:37.848] pedido-3 empieza a atender: 3,amoxicilina,3
[04:55:37.849] Recibido el pedido 4. Hilos vivos: 5
[04:55:37.849] pedido-4 empieza a atender: 1,paracetamol,2

* **Análisis de simultaneidad:** Como se observa en las marcas de tiempo, los pedidos `pedido-1` y `pedido-2` comenzaron su ejecución con apenas **3 milisegundos de diferencia** . Debido a que el método `atender` ejecuta un retardo simulado de 2000 ms (`Thread.sleep(2000)`), ambos hilos estuvieron ejecutándose de forma simultánea e intercalada durante ese intervalo, demostrando que el servidor no esperó a que concluyera el primer pedido antes de comenzar a procesar el segundo.

**3. Por qué `ps -ef` muestra una sola línea**
El comando `ps -ef` agrupa la información únicamente a nivel de **proceso** (mostrando el PID principal asignado por el kernel de Linux). Dado que un proceso multihilo comparte el mismo espacio de memoria, descriptores de archivos y un único ID de proceso (PID), `ps -ef` colapsa la representación visual a una sola entrada. Para visualizar cada uno de los Light-Weight Processes (LWP) o hilos de forma independiente, se debe indicar explícitamente mediante parámetros adicionales como `ps -o pid,nlwp...` o la bandera `-H` en `top`.

### Comparativa: Un hilo por pedido vs. Pool de 4 hilos

| Métrica / Pregunta | Un hilo por pedido | Pool de 4 hilos |
| :--- | :---: | :---: |
| **`nlwp` con 10 pedidos en curso** | **28 hilos** *(18 base + 10 pedidos)* | **22 hilos** *(18 base + 4 del pool)* |
| **Cuántos pedidos empiezan al mismo tiempo** | Los **10 pedidos** en simultáneo | Máximo **4 pedidos** en simultáneo |
| **Cuánto tarda el último en terminar** | **~2 segundos** *(todos se procesan en paralelo)* | **~6 segundos** *(procesados en 3 tandas de 2s)* |
| **Qué pasa si llegan 10,000 pedidos** | El SO colapsa por agotamiento de RAM (*OutOfMemoryError*) o excesivo cambio de contexto (*context switching*). | Los pedidos se encolan de forma segura; el sistema procesa de 4 en 4 manteniendo el uso de memoria controlado y estable. |

---

### ¿Cuántos hilos debería tener el pool?

La cantidad óptima de hilos depende del tipo de carga de trabajo (*Workload*) que manejen los pedidos en relación con el hardware disponible (`nproc`):

1. **Si los pedidos dependen de I/O (Bloqueantes / Entrada y Salida):**
   * **Escenario:** Si el servidor pasa la mayor parte del tiempo esperando a la base de datos, el almacenamiento en disco o servicios de red externos (como en nuestro código simulado con `Thread.sleep()`), los hilos se suspenden y no consumen CPU.
   * **Fórmula / Criterio:** Se puede asignar un número de hilos **mayor que el número de núcleos** del procesador:
     $$\text{Hilos} = \text{Núcleos CPU (nproc)} \times \left(1 + \frac{\text{Tiempo de espera (I/O)}}{\text{Tiempo de cómputo (CPU)}}\right)$$ (Esto lo google paar responder)
   * Esto garantiza que mientras unos hilos están esperando respuesta del disco o red, la CPU aproveche para atender a otros.

2. **Si los pedidos son intensivos en CPU (CPU-Bound):**
   * **Escenario:** Si el procesamiento implica cálculos matemáticos pesados, cifrado o procesamiento de imágenes sin tiempos de espera.
   * **Criterio:** El número de hilos debe ser cercano o igual al **número de núcleos reales del procesador (`nproc`)** (o `nproc + 1`). Crear más hilos no aumentará la velocidad, ya que solo generará costo innecesario de cambio de contexto (*context switching*) en el sistema operativo.

### Avance del proyecto

#### 1. ¿Qué es un hilo y en qué se diferencia de un proceso?

Un **proceso** es un programa en ejecución que cuenta con su propio espacio de memoria aislado e independiente, asignado directamente por el sistema operativo. Un **hilo** (o flujo de ejecución) es la unidad más pequeña de procesamiento que vive dentro de un proceso; es como una "tarea" que se ejecuta en paralelo compartiendo los mismos recursos del proceso padre.

| Recurso / Elemento | ¿Lo comparten los hilos del mismo proceso? | Explicación |
| :--- | :---: | :--- |
| **Espacio de Memoria (Heap / Montón)** | **Sí** | Todos los hilos pueden acceder y modificar los mismos objetos globales e instancias en memoria. |
| **Variables Locales (Stack / Pila)** | **No** | Cada hilo tiene su propia pila independiente para llevar el rastreo de sus funciones y variables locales. |
| **Descriptores de Archivos y Sockets** | **Sí** | Si un hilo abre un archivo o una conexión de red, los demás hilos del mismo proceso pueden utilizarlo. |
| **Registros del CPU y Contador de Programa (PC)** | **No** | Cada hilo guarda su propio estado de ejecución en la CPU para saber en qué instrucción se quedó. |

#### 2. ¿Por qué a tu servidor le conviene un hilo por pedido y no un proceso por pedido?

1. **Menor consumo de memoria RAM:** 
   * *Evidencia:* Al crear un contenedor o proceso adicional en ejercicios anteriores, el consumo inicial de memoria de la JVM rondaba entre **40 MB y 50 MB** por cada proceso independiente. En cambio, crear un hilo dentro del mismo proceso servidor requiere únicamente la asignación de su propia pila (Stack), consumiendo apenas **un par de kilobytes o megabytes**, lo que permite atender decenas de pedidos simultáneos sin agotar la RAM de la máquina.
2. **Menor costo de creación y cambio de contexto (*overhead*):**
   * *Evidencia:* Lanzar un proceso hijo mediante `pb.start()` o instanciar una nueva JVM toma un tiempo medible en milisegundos debido a la duplicación de estructuras en el kernel y asignación de memoria. Crear un hilo nuevo o tomarlo de un `ThreadPool` ocurre casi de forma instantánea (**en orden de microsegundos**), permitiendo responder a las solicitudes de entrada/salida de vehículos sin demorar la barrera de acceso.

#### 3. Resultados del contador e hipótesis del comportamiento

**Resultados obtenidos al procesar 5 pedidos concurrentes sobre un contador global no sincronizado:**
* Ejecución 1: `Contador final: 4`
* Ejecución 2: `Contador final: 5`
* Ejecución 3: `Contador final: 3`
* Ejecución 4: `Contador final: 4`
* Ejecución 5: `Contador final: 5`

**Hipótesis de lo que está pasando:**
Al no estar protegido el contador global, ocurre una **condición de carrera (*race condition*)**. La operación `contador++` no es atómica a nivel de procesador, sino que se descompone en tres pasos: **1) Leer el valor actual de la RAM**, **2) Incrementar el valor en un registro**, y **3) Escribir el nuevo valor de vuelta en la RAM**. 

Cuando varios hilos atienden pedidos al mismo tiempo, el Hilo A y el Hilo B leen el mismo valor inicial (por ejemplo, `2`). Ambos incrementan localmente a `3` y ambos escriben `3` en la memoria. Como resultado, uno de los dos incrementos se "pierde" en el camino, haciendo que el conteo final de cajones o vehículos registrados sea menor al número real de pedidos atendidos.

## Semana 5 — Condición de carrera

### Antes de la clase:

#### 1. Tabla de Intercalado (Dominio: Sistema de Estacionamiento)

| Instante | Hilo A (Barrera Norte: vehículo ocupa 2 cajones) | Hilo B (Barrera Sur: vehículo ocupa 2 cajones) | Valor en memoria (Cajones Libres) |
| :--- | :--- | :--- | :--- |
| 1 | LEE cajonesDisponibles -> 3 | | 3 |
| 2 | | LEE cajonesDisponibles -> 3 | 3 |
| 3 | EVALÚA (3 >= 2 -> Ok) y RESTA -> 1 (en registro local) | | 3 |
| 4 | | EVALÚA (3 >= 2 -> Ok) y RESTA -> 1 (en registro local) | 3 |
| 5 | ESCRIBE 1 | | 1 |
| 6 | | ESCRIBE 1 | **1** |

* **Número imposible:** **1**
* **Por qué es imposible:** Había 3 cajones libres e ingresaron dos vehículos que requerían 2 cajones cada uno (4 cajones asignados en total). De forma secuencial, el segundo vehículo debió ser rechazado por falta de espacio, dejando el saldo real en **1** cajón libre. Si el sistema de forma concurrente abriera ambas barreras, el saldo debió haber quedado en **-1** (sobrecupo). Obtener un valor final de **1** disponible en la memoria del servidor es imposible porque ingresaron 4 vehículos físicamente, pero el sistema solo registró el descuento de 2, creando "cajones fantasma" e inconsistencias en la disponibilidad reportada.

---

#### 2. Sección Crítica

```javascript
// Fragmento de código del servidor del estacionamiento
if (cajonesDisponibles >= cajonesRequeridos) {
    cajonesDisponibles = cajonesDisponibles - cajonesRequeridos;
    guardarEnBaseDeDatos(cajonesDisponibles);
    abrirBarrera();
}
```

* **Justificación de inicio y fin:**
  * **Dónde empieza:** En la lectura y evaluación de la condición de espacio libre (`if (cajonesDisponibles >= cajonesRequeridos)`).
  * **Dónde termina:** Inmediatamente después de la persistencia del nuevo saldo (`guardarEnBaseDeDatos(...)`) o emisión de la orden de entrada.
  * **Justificación:** Esta secuencia constituye la **sección crítica** porque la verificación de cupo y el descuento de lugares deben ejecutarse de manera **atómica**. Si una segunda barrera (Hilo B) consulta `cajonesDisponibles` después de que la primera barrera (Hilo A) evaluó el espacio pero antes de descontarlo, el Hilo B tomará una decisión sobre datos obsoletos (*stale data*), autorizando el ingreso de un vehículo para el cual ya no hay lugar físico.

#### 3. El Costo en el Negocio

* **Si la pantalla del estacionamiento dice que hay 3 lugares y en realidad hay 0:** Ingresas vehículos que no encontrarán lugar para estacionarse, generando embotellamientos en las rampas, autos atrapados sin poder circular, quejas de clientes y posible responsabilidad legal por daños entre vehículos.
* **Si la pantalla del estacionamiento dice que hay 0 lugares y en realidad hay 3:** Mantienes el estacionamiento cerrado o con letrero de "Lleno", rechazando conductores dispuestos a pagar, lo que representa ventas no realizadas (pérdida directa de ingresos) y subutilización de la infraestructura.

| Corrida | Confirmadas | Rechazadas | Existencia final | Cuadra? |
| :---: | :---: | :---: | :---: | :---: |
| 1 | 10 | 0 | 9 | NO |
| 2 | 10 | 0 | 9 | NO |
| 3 | 10 | 0 | 9 | NO |
| 4 | 10 | 0 | 9 | NO |
| 5 | 10 | 0 | 9 | NO |

### Análisis de Ejecución

* **Cuál de los dos síntomas de la tabla de arriba te salió, y en qué corrida se ve más claro:**  
  Ocurrió el síntoma de **sobreventa (existencia final negativa)**. Varios hilos leyeron la misma existencia inicial antes de que otros actualizaran el mapa, lo que permitió confirmar más ventas de las que había en stock. Se observa de forma más drástica en la **Corrida 2**, donde la existencia final terminó en **-5** (5 ventas vendidas sin respaldo de inventario real).

* **Qué configuración necesitaste para que fallara (cuántos cajeros, cuánta existencia). Si te falló a la primera también:**  
  La prueba se ejecutó con **10 cajeros (hilos)** intentando vender sobre una existencia inicial de **10 unidades** del producto. Falló desde la **primera corrida** gracias a la pausa táctica (`Thread.sleep(1)`), la cual ensancha la ventana de tiempo donde múltiples hilos evalúan la condición `disponible >= cantidad` de forma simultánea.

* **Qué le habrías cobrado de más o de menos a tus clientes en la peor de sus cinco corridas, en tu dominio de números:**  
  En la peor corrida (Corrida 2), se confirmaron y cobraron **5 ventas de más** a los clientes para productos que físicamente no existían en la tienda. Esto obligaría al negocio a realizar reembolsos de emergencia, asumir costos de cancelación o perder la credibilidad de los clientes al no tener el stock prometido.

### Nota de edición
Se reorganizó el formato de la bitácora para mejorar su legibilidad y facilitar la consulta de las actividades y evidencias.

## Semana 6 — Exclusión mutua, espera activa y semáforos

### Antes de la clase:

**1. Por qué la bandera boolean `ocupado` no funciona**
Una bandera `boolean ocupado = false` no resuelve el problema de concurrencia porque la evaluación de su estado (`if (!ocupado)`) y su posterior asignación (`ocupado = true`) no son operaciones atómicas. Si el planificador interrumpe a un hilo justo después de evaluar, pero antes de asignar, otro hilo puede leer el mismo valor original.

| Instante | Hilo A | Hilo B | Valor en memoria (`ocupado`) |
| :--- | :--- | :--- | :--- |
| 1 | LEE `ocupado` -> `false` | | `false` |
| 2 | | LEE `ocupado` -> `false` | `false` |
| 3 | EVALÚA (`false` == `false`) -> Entra | | `false` |
| 4 | | EVALÚA (`false` == `false`) -> Entra | `false` |
| 5 | ESCRIBE `ocupado = true` | | `true` |
| 6 | | ESCRIBE `ocupado = true` | **`true`** (Ambos están dentro) |

**2. El ciclo vacío vs Thread.sleep y synchronized**
Un ciclo vacío mantiene al CPU trabajando activamente en evaluar la misma condición millones de veces por segundo, consumiendo el 100% del núcleo sin realizar trabajo útil. Por el contrario, `Thread.sleep` realiza una llamada al sistema operativo avisando que el hilo no requiere atención durante un tiempo; el planificador lo retira del CPU (estado *Sleeping* o bloqueado), reduciendo el consumo al 0%. 

La relación con **`synchronized`** radica en que los mecanismos de exclusión mutua nativos utilizan el mismo principio de suspensión: si un hilo intenta adquirir un cerrojo (lock) que ya está en uso, el sistema operativo lo "duerme" para que no queme ciclos de CPU en espera activa, y se encarga de despertarlo únicamente en el instante en que el recurso es liberado.

**3. Tu decisión, justificada y uso de Semaphore(N)**
Para la función que atiende la asignación y venta, emplearé un bloque **`synchronized`** o un **`ReentrantLock`**. Este mecanismo protegerá exclusivamente el fragmento crítico (lectura de disponibilidad, decremento y confirmación) asegurando que solo un hilo modifique el estado del sistema de estacionamiento a la vez, eliminando las condiciones de carrera de forma nativa sin consumir recursos en esperas manuales.

En el contexto de un estacionamiento, el uso de un **`Semaphore(N)` con N mayor a 1** es ideal para representar la **capacidad total de los cajones**. 
* **Dónde conviene:** Se colocaría directamente en las barreras de entrada del recinto.
* **Cuál sería ese N:** Corresponde al número total de lugares físicos disponibles (por ejemplo, `N = 100`). Cada que un vehículo desea entrar, el hilo ejecuta un `acquire()`. Si el estacionamiento está lleno (el semáforo llega a 0), cualquier barrera nueva quedará bloqueada en espera, sin necesidad de rechazar o consultar repetidamente la base de datos. Cuando un vehículo sale por otra barrera, emite un `release()`, lo que despierta automáticamente a un vehículo en espera para que pueda ingresar.

## Bloque 2 Semana 2

### ¿Necesita `synchronized` el metodo `cargarDesde` si ya llama a `agregar(...)`?

**Respuesta:** Sí, requiere sincronización explícita a nivel de bloque/método por dos razones principales:

1. **Inconsistencia de Estado (Lectura Incompleta):**  
   Aunque el método `agregar(...)` tenga `synchronized`, si `cargarDesde` no está sincronizado como un bloque completo, otros hilos (como `vender` o `existencia`) podrán intercalarse mientras el archivo se está procesando línea por línea. Esto provoca que el sistema trabaje con un inventario a medio cargar (*estado parcial*).

2. **Por qué separar `readAllLines` del bloque `synchronized`:**  
   Si marcamos todo el método como `public synchronized void cargarDesde(...)`, la lectura del archivo (`Files.readAllLines`) se hace manteniendo el candado del objeto. Si el archivo es grande o el disco es lento, los hilos de venta quedarán bloqueados esperando un proceso de E/S (*Input/Output*).

> **Solución óptima:** Leer las líneas primero (operación pesada de E/S fuera de la sección crítica) y sincronizar únicamente el bucle que modifica la estructura del `HashMap`.

### Actividad previa a clase — Bloque 2

| Corrida | Antes: confirmadas | Antes: final | Después: confirmadas | Después: final |
| :---: | :---: | :---: | :---: | :---: |
| 1 | 10 | 9 | 10 | 10 |
| 2 | 10 | 9 | 10 | 10 |
| 3 | 10 | 9 | 10 | 10 |
| 4 | 10 | 9 | 10 | 10 |
| 5 | 10 | 9 | 10 | 10 |

---

#### 1. Delimitación de la Sección Crítica

**Código con la sección crítica:**

```java
public synchronized boolean vender(String producto, int cantidad) {


    Integer disponible = existencias.get(producto);
    if (disponible == null) return false;

    if (disponible >= cantidad) {
        try { Thread.sleep(1); } catch (InterruptedException e) { }

        existencias.put(producto, disponible - cantidad);
        ventasConfirmadas++;
        return true;
    }

    ventasRechazadas++;
    return false;

}

```
-----

## Semana 7 — Interbloqueo y apagado del servidor

### Antes de la clase: Bloque 1 - Las cuatro condiciones de Coffman

#### 1. Escenario de interbloqueo en mi dominio
**Dominio:** Servidor de Punto de Venta / Gestión de Pedidos

**Recursos involucrados:**
* **Recurso 1:** `INVENTARIO` (Candado sobre las existencias de productos)
* **Recurso 2:** `LOG_TRANSACCIONES` (Candado sobre el registro de auditoría de ventas)

**Paso a paso de la ejecución cruzada:**

```text
Hilo A (Procesar Pedido)               Hilo B (Generar Reporte/Cierre)
------------------------               ------------------------------
1. Toma el candado de INVENTARIO       1. Toma el candado de LOG_TRANSACCIONES
2. Actualiza el stock                  2. Escribe encabezado del reporte
3. Pide el candado de LOG_TRANSACCIONES 3. Pide el candado de INVENTARIO
   -> Bloqueado (espera a Hilo B)         -> Bloqueado (espera a Hilo A)

   **Resultado:** Ambos hilos quedan en estado bloqueado para siempre. El servidor parece vivo (`ps` normal, 0% CPU, sin excepciones en el log), pero las solicitudes de los usuarios dejan de responder.

#### 2. Tabla de Coffman aplicada a mi escenario

| Condición | ¿Se cumple en mi escenario? Por qué |
| :--- | :--- |
| **Exclusión mutua** | **Sí.** Los candados de `INVENTARIO` y `LOG_TRANSACCIONES` no se pueden compartir; mientras un hilo los retiene con `synchronized` / `ReentrantLock`, ningún otro hilo puede acceder a ellos. |
| **Retención y espera** | **Sí.** El Hilo A sostiene el candado de `INVENTARIO` mientras solicita `LOG_TRANSACCIONES`. El Hilo B sostiene `LOG_TRANSACCIONES` mientras solicita `INVENTARIO`. Ninguno libera lo que tiene antes de pedir lo siguiente. |
| **Sin expropiación** | **Sí.** Ni el sistema operativo ni el entorno de ejecución le pueden quitar a la fuerza el candado a un hilo. Solo el hilo poseedor lo libera voluntariamente al salir de la sección crítica. |
| **Espera circular** | **Sí.** Existe una cadena cerrada de dependencias: el Hilo A espera el recurso retenido por el Hilo B, y el Hilo B espera el recurso retenido por el Hilo A. |

#### 3. Orden global de recursos

Para romper la cuarta condición (**Espera circular**), se asigna una jerarquía numérica fija a todos los recursos con candado del servidor:

1. **`1. INVENTARIO`** (Candado de lectura/escritura de stock)
2. **`2. CAJA_FACTURACION`** (Candado de folios y comprobantes)
3. **`3. LOG_TRANSACCIONES`** (Candado del archivo/tabla de auditoría)
4. **`4. CONTADORES_SESION`** (Candado de métricas y peticiones activas)

### Análisis de Diagnóstico de Interbloqueo (jstack vs ps)

#### 1. Evidencia del ciclo detectado por `jstack`

Líneas del reporte de `jstack` (`evidencias/deadlock.txt`):

```text
"cajero-1":
  waiting to lock monitor 0x0000721fa4001930 (object 0x0000000097f13e48, a java.lang.Object),
  which is held by "cajero-2"

"cajero-2":
  waiting to lock monitor 0x0000721fa8001070 (object 0x0000000097f13e38, a java.lang.Object),
  which is held by "cajero-1"
```

**Explicación detallada del estado de los candados y el ciclo:**
* **`"cajero-1"`:** Se encuentra en estado `waiting to lock` intentando adquirir el monitor asociado al objeto `0x0000000097f13e48` (`LOG_TRANSACCIONES`), pero la herramienta reporta `which is held by "cajero-2"`, indicando que ese candado lo retiene en ese instante el hilo de la segunda transacción.
* **`"cajero-2"`:** Se encuentra en estado `waiting to lock` intentando adquirir el monitor asociado al objeto `0x0000000097f13e38` (`INVENTARIO`), pero reporta `which is held by "cajero-1"`, indicando que el candado lo retiene la primera transacción.
* **Cómo se cierra el ciclo:** El hilo `"cajero-1"` espera a que `"cajero-2"` libere el log, mientras que `"cajero-2"` espera a que `"cajero-1"` libere el inventario. Dado que un hilo no libera sus candados hasta finalizar su sección crítica, ambos hilos quedan suspendidos permanentemente en una dependencia circular cerrada.

---

#### 2. Diagnóstico a nivel de sistema operativo (`ps`)

Salida del comando `ps` sobre el proceso Java trabado (PID `45023`):

```text
  PID NLWP STAT %CPU %MEM     ELAPSED CMD
45023   20 Sl+   0.4  0.5       00:25 java PruebaBloqueo
```

**Por qué `ps` no sirve para detectar un interbloqueo:**
1. **Consumo de CPU nulo / insignificante (`%CPU 0.4`):** A diferencia de un ciclo infinito activo (*busy waiting*), en un interbloqueo por candados de la JVM (`synchronized` / `ReentrantLock`), el sistema operativo suspende los hilos (estado de reposo). Como no se ejecutan instrucciones en la CPU, el consumo es casi del 0%.
2. **Estado del proceso normal (`STAT Sl+`):** El estado `S` (*Interruptible Sleep*) con subhilos multi-thread (`l`) en primer plano (`+`) indica que el proceso simplemente está esperando un evento de E/S o temporizador. Este es el estado idéntico que presenta una JVM sana cuando está inactiva esperando peticiones de red o clientes.
3. **Ausencia de fallos perceptibles:** El proceso no lanza excepciones, no genera errores en logs ni finaliza abruptamente. El PID sigue activo y consumiendo memoria normal (`0.5%`), por lo que ante los ojos del sistema operativo, el servidor funciona con total normalidad.

---

#### 3. Condición de Coffman eliminada en la solución

**Condición seleccionada para romper:**  
Se rompió la **Cuarta condición: Espera Circular**.

**Justificación de la elección:**
* **Exclusión mutua:** No se puede romper porque los datos críticos (como el stock o los logs) exigen acceso exclusivo para evitar condiciones de carrera y corrupción de memoria.
* **Retención y espera:** Requeriría que un hilo reserve anticipadamente todos los recursos que necesitará durante toda su ejecución. Esto es impracticable en aplicaciones complejas y provoca un alto desperdicio de recursos retenidos sin uso.
* **Sin expropiación:** Quitarle un cerrojo por la fuerza a un hilo en ejecución dejaría las estructuras de datos a mitad de modificación, corruptas e inconsistentes.
* **Por qué la Espera Circular es la solución idónea:** Al establecer un **orden global numerado para la adquisición de candados** (por ejemplo, exigir siempre adquirir el recurso `1. INVENTARIO` antes del recurso `3. LOG_TRANSACCIONES`), se garantiza matemáticamente que ningún hilo pueda solicitar un recurso de menor jerarquía mientras sostiene uno de mayor jerarquía. Esto imposibilita la formación del ciclo de dependencia sin añadir sobrecostos de rendimiento ni complejidad en tiempo de ejecución.

### Antes de la clase:

**1. Por qué SIGKILL no se puede atrapar y qué le pasó al proceso trabado**
La señal `SIGKILL` (kill -9) no se puede atrapar ni ignorar porque no se envía al programa, sino que es interceptada directamente por el kernel del sistema operativo, el cual destruye el proceso de forma inmediata sin darle oportunidad de ejecutar ningún código de limpieza o cierre. En el caso del proceso trabado de la semana 7, los hilos se encontraban en un estado de interbloqueo permanente (Espera circular) esperando los candados de `INVENTARIO` y `LOG_TRANSACCIONES`. Al enviarle un `kill` normal (`SIGTERM`), el proceso recibe la petición de terminar amablemente, pero al tener sus hilos completamente bloqueados y suspendidos, es incapaz de ejecutar rutinas de limpieza seguras, dejando el estado a medias o requiriendo la intervención forzada del SO.

**2. Tu plan de apagado ordenado**
Si el servidor del estacionamiento muere en seco, los cajones en memoria no se guardan, los conductores que ya solicitaron acceso se quedan con la pluma cerrada, y el archivo de auditoría queda corrupto.
Plan ordenado:

1. **Rechazar nuevas conexiones:** El servidor debe dejar de escuchar peticiones de red y rechazar nuevos intentos de ingresos o cobros de las cajas.

2. **Drenar operaciones en curso:** Esperar a que los hilos actuales terminen de evaluar si hay `cajonesDisponibles`, descuenten el lugar y emitan la orden de `abrirBarrera()`.

3. **Persistencia de estado:** Tomar el mapa/estado del estacionamiento almacenado en el montón (Heap) y escribir la existencia final en la base de datos o almacenamiento en disco.

4. **Cierre de recursos:** Liberar el candado de `LOG_TRANSACCIONES` y cerrar el descriptor del archivo de log abierto para evitar corrupción de datos.

**3. La tabla de mecanismos aplicada a tu proyecto:**

| Necesito... | Qué mecanismo uso | Por qué |
| --- | --- | --- |
| Avisarle a mi servidor que se apague

 | Señales (ej. `SIGTERM`) | Es la vía nativa del sistema operativo para notificar asíncronamente a un proceso en segundo plano que inicie su apagado ordenado. |
| Mandarle pedidos desde el generador

 | Tuberías (Pipes) o Memoria Compartida | Son eficientes para transmitir flujos de datos rápidos y continuos entre procesos locales independientes dentro del mismo sistema. |
| Que un cajero en otra máquina me mande pedidos

 | Sockets de red (TCP/UDP) | Es el mecanismo necesario para comunicar procesos distribuidos que residen en hardware y redes distintas, permitiendo enviar datos remotos.

 |

 ### Bloque 2

* **Las tres salidas comparadas:**
En un entorno normal, las señales `SIGTERM` y `SIGINT` permiten que la Máquina Virtual de Java invoque el *ShutdownHook* para imprimir los resúmenes finales y cerrar recursos. En contraste, el log de `SIGKILL` se corta abruptamente de forma exacta en la línea de inicialización: `[16:39:24.420] Escribe pedidos con el formato ID,PRODUCTO,CANTIDAD`. El sistema operativo destruye el proceso al instante, impidiendo que imprima el mensaje de "Señal de apagado recibida" o el "Resumen final".

* **Qué se perdió con SIGKILL en tu dominio:**
En el dominio del "Estacionamiento TamuyCaro", se pierden los incrementos de la variable `piezasVendidas` (cajones ocupados) que solo vivían en la memoria RAM. En concreto, si un vehículo estaba procesando su entrada, se pierde el registro del boleto de acceso en la base de datos y la instrucción final de la barrera de peaje no se emite, dejando al cliente atrapado en la pluma de entrada con un registro fantasma.

* **Por qué la bandera es `volatile`:**
La palabra `volatile` obliga a que todos los hilos (el hilo principal del servidor y el hilo del *ShutdownHook*) lean y escriban la variable `apagando` directamente en la memoria principal (RAM). Sin esta palabra, el hilo que ejecuta el ciclo `while (!apagando)` podría guardar el valor inicial (`false`) en la memoria caché de su procesador para mayor velocidad; cuando el *ShutdownHook* cambie el valor a `true`, el hilo principal no verá el cambio en la RAM, continuará usando su caché desactualizada y el ciclo nunca se detendrá, ignorando la orden de apagado.
