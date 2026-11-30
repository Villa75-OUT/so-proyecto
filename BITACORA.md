# Bitácora del proyecto
.

## Semana 1 - Encuadre y configuración del entorno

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

## Semana 2 - Procesos y arquitectura del sistema

### Avance del proyecto Semana 2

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

## Semana 3 - Contenedores y gestión de memoria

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

## Semana 4 - Hilos y concurrencia

### Hilos: pedidos concurrentes (U2)

### Antes de la clase:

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

## Semana 5 - Condicion de Carrera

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

### Notas Cambios Bitacora
Se le dio un formato mas legible a la bitacora ya que se encontraba algo desordenada

### Evidencia de ejecución corregida (5 corridas, 1,000 hilos)

Se ejecutó localmente `PruebaCarrera 10 1000` cinco veces. La captura de terminal confirma estos resultados en las cinco corridas:

| Corrida | Inicial | Solicitudes | Confirmadas | Rechazadas | Final | CUADRA |
|:--:|--:|--:|--:|--:|--:|:--:|
| 1 | 10 | 1,000 | 10 | 990 | 0 | true |
| 2 | 10 | 1,000 | 10 | 990 | 0 | true |
| 3 | 10 | 1,000 | 10 | 990 | 0 | true |
| 4 | 10 | 1,000 | 10 | 990 | 0 | true |
| 5 | 10 | 1,000 | 10 | 990 | 0 | true |

En cada ejecución, confirmadas + rechazadas = 1,000 y existencia inicial − confirmadas = existencia final (10 − 10 = 0). La prueba protegida no presenta sobreventa y conserva el inventario consistente.

La evidencia actual está en `evidencias/carrera_resuelta.txt`. `evidencias/carrera.txt` queda como histórico de la ejecución anterior con 10 cajeros.

## Semana 6 - Exclusión mutua, espera activa y semáforos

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


### Antes de la clase Bloque 2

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

## Semana 7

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


### Evidencia real de jstack (captura local)

La captura confirma `Found one Java-level deadlock` y `Found 1 deadlock`. `cajero-1` espera un monitor retenido por `cajero-2`, y `cajero-2` espera uno retenido por `cajero-1`: queda demostrada la espera circular. El extracto se registró en `evidencias/deadlock.txt` (no es el volcado completo).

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

## Semana 8 - Señales y apagado ordenado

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

### Pruebas de señales ejecutadas y verificadas (11 de noviembre de 2026)

Se ejecutó el servidor en tres procesos independientes y se envió una señal distinta a cada uno. Las salidas reales se guardaron en `evidencias/senales.txt`.

| Señal | PID | Resultado observado |
|---|---:|---|
| `SIGTERM` | 70143 | Se imprimió "Señal de apagado recibida", seguido del resumen final. |
| `SIGINT` | 70186 | Se imprimió "Señal de apagado recibida", seguido del resumen final. |
| `SIGKILL` | 70219 | El proceso terminó sin ejecutar el `ShutdownHook`; no aparece resumen final. |

En las tres ejecuciones se recibieron 0 pedidos y se registraron 0 piezas vendidas. Por lo tanto, esta prueba comprueba la diferencia entre las señales y el comportamiento del `ShutdownHook`, pero **no comprueba todavía el drenado de pedidos activos**. `SIGTERM` y `SIGINT` permiten el cierre ordenado de la JVM; `SIGKILL` es aplicado directamente por el kernel y no puede ser interceptado por el programa.



### Tabla comparativa final

| Política | Espera promedio | Retorno promedio | Quién sale perjudicado |
| --- | --- | --- | --- |
| **FIFO** | 8 | 11.75 | Pedidos cortos al final de la fila (sufren el *efecto convoy* esperando a que terminen los largos). |
| **SJF** | 2.75 | 6.5 | Pedidos de larga duración (se posponen indefinidamente si entran pedidos cortos constantes). |
| **Round Robin (q=2)** | 5.5 | 9.25 | Pedidos largos, que sufren múltiples cambios de contexto e interrupciones, extendiendo su tiempo de retorno final. |

---

### Elección para el negocio (Dominio: Estacionamiento)



Para un sistema de estacionamiento, la política más conveniente es **SJF (o Round Robin con prioridad para peticiones cortas de entrada/salida)**.

**Justificación y consecuencia concreta:**
La inmensa mayoría de las solicitudes en el estacionamiento son breves (consultar espacio, emitir ticket o enviar orden a la barrera de peaje en 2 segundos). Si usáramos **FIFO**, un conductor que intenta ingresar a la rampa y solo necesita tomar su boleto en 3 segundos quedaría atascado detrás de un proceso largo (por ejemplo, la resolución manual de una tarjeta de crédito rechazada o un boleto perdido que toma 3 minutos en la caja). La consecuencia concreta es un embotellamiento vehicular que bloquea la avenida principal de acceso, haciendo que clientes con operaciones rápidas se desespere, abandonen la fila o generen congestión física fuera del recinto.

---

### Análisis de cambios de contexto (`grep ctxt /proc/TU_PID/status`)

La salida del archivo `/proc/TU_PID/status` reporta dos métricas de cambios de contexto:

* **`voluntary_ctxt_switches` (Voluntarios):** Ocurren cuando un hilo cede el CPU voluntariamente porque está esperando una operación de Entrada/Salida (I/O), una lectura/escritura en socket de red, acceso a disco, o porque se suspendió explícitamente mediante `Thread.sleep()`, `wait()` o un candado de sincronización (`synchronized` / `ReentrantLock`).
* **`nonvoluntary_ctxt_switches` (Involuntarios):** Ocurren cuando el planificador del kernel de Linux le quita a la fuerza el CPU al hilo porque se le agotó su cuota de tiempo de ejecución (*quantum*) o llegó un proceso de mayor prioridad.

**Qué indica la proporción en el servidor:**
Si la proporción muestra una **prevalencia abrumadora de cambios voluntarios** frente a no voluntarios, confirma que el servidor de pedidos es una aplicación orientada a **I/O (I/O-Bound)** y concurrencia por bloqueos. En lugar de saturar los núcleos realizando cómputo intensivo (CPU-bound), los hilos pasan la mayor parte del tiempo esperando peticiones de red, interactuando con la base de datos o suspendidos en temporizadores de espera.

Correcciones al Bloque 1

En la sección "Análisis de cambios de contexto" agrega la salida real (corre el servidor con carga y, mientras corre, en otra terminal):

bash
java -cp src GeneradorPedidos 100 | java -cp src ServidorPedidos SJF > /dev/null &
grep ctxt /proc/$(pgrep -f "java -cp src ServidorPedidos")/status
text
voluntary_ctxt_switches:     ___
nonvoluntary_ctxt_switches:  ___

Y cierra el análisis con una frase con tus números, por ejemplo:

Mi servidor tiene ___ cambios voluntarios contra ___ no voluntarios (proporción ___ a 1). Casi todo el tiempo los trabajadores están dormidos en Thread.sleep o en wait(), así que sueltan el procesador por su cuenta y casi nunca agotan el quantum. Es un servidor orientado a E/S, no a CPU.

Antes de la clase: Bloque 2

Comandos usados (desde ~/so-proyecto, con javac *.java ya hecho en src/):

bash
{
  echo "===== FIFO ====="
  java -cp src GeneradorPedidos 50 | java -cp src ServidorPedidos FIFO
  echo "===== SJF ====="
  java -cp src GeneradorPedidos 50 | java -cp src ServidorPedidos SJF
} > evidencias/planificacion.txt 2>&1

grep -E "promedio|Politica|maxima" evidencias/planificacion.txt
	FIFO	SJF
Espera promedio	___ ms	___ ms
Espera máxima	___ ms	___ ms
Cuál fue el pedido más perjudicado	pedido ___ (cantidad ___)	pedido ___ (cantidad ___)

¿Coincide con lo que calculé a mano en el bloque 1? ___ (Sí/No). En el ejercicio a mano SJF bajó la espera de 8 a 2.75. En mi servidor SJF bajó la espera promedio de ___ a ___ ms. La magnitud cambia porque aquí hay 2 trabajadores en lugar de 1 procesador, los pedidos no llegan todos exactamente en el instante 0 (el horaLlegada se estampa al leer cada línea), y los tiempos son aleatorios (1 a 5 unidades, 200 ms por unidad). Lo que sí coincide es la tendencia: SJF gana en el promedio.

¿Cuál es el pedido que más esperó con SJF y cuánto? El pedido ___ (___, cantidad ___) esperó ___ ms. Es el que sufre la inanición: SJF siempre prefiere a los pedidos más chicos, así que los de cantidad 4 y 5 se quedan al final de la cola mientras sigan llegando pedidos cortos.

¿Qué política dejaría en mi negocio y qué le diría al cliente que quedó al final? Dejaría ___ (SJF con envejecimiento). En el estacionamiento la mayoría de las operaciones son cortas (cobrar un boleto, levantar la pluma) y no quiero una fila en la rampa por una operación larga. Al cliente que queda al final (por ejemplo, un autobús o una pensión mensual) le diría que su trámite tarda más por ser más grande, pero que con el envejecimiento su prioridad sube cada segundo que espera, así que tiene un tope de espera y nunca se queda sin atender.

Bloque extra: prioridades reales con nice (opcional)
Prioridad (nice)	Tiempo con la máquina saturada	%CPU obtenido
-10 (alta)	___	___
0 (normal)	___	___
19 (baja)	___	___

¿Con la máquina descargada cambia algo el nice? ___. Sin competencia por el procesador sobra CPU para todos, así que el nice no influye: solo importa cuando hay más procesos listos que núcleos.

¿A qué proceso le pondría nice alto y a cuál bajo en producción? Al respaldo nocturno le pondría nice alto (nice -n 19): puede tardar más, pero no debe quitarle CPU al servidor que atiende a los cajeros. Al servidor de pedidos le pondría nice bajo (0 o negativo) porque cada milisegundo que espera lo siente un conductor en la pluma.

Durante la clase

La carrera de políticas (100 pedidos)

Espera promedio FIFO	Espera promedio SJF	Espera máxima SJF
___ ms	___ ms	___ ms

Una política puede mejorar el promedio de todos empeorando muchísimo la vida de uno.

Inanición provocada (java -cp src GeneradorPedidos 60 gigante | java -cp src ServidorPedidos SJF): el pedido 999 (cantidad 50) esperó ___ ms antes de que lo empezaran a atender, mientras se despachaban pedidos de 1 a 5.

Envejecimiento (... ServidorPedidos SJF <divisor>):

Constante de envejecimiento	Espera promedio	Espera máxima
Sin envejecimiento (SJF puro)	___	___
/1000 (1 punto por segundo)	___	___
/100 (10 puntos por segundo)	___	___
/10	___	___

Con una constante muy agresiva SJF se parece cada vez más a FIFO: el envejecimiento es una perilla entre las dos políticas.

Avance del proyecto

1. Qué es el quantum y por qué existe. Qué pasaría sin él. El quantum es el tiempo máximo que un proceso puede usar el procesador antes de que el SO se lo quite. Existe porque un temporizador de hardware interrumpe al procesador cada cierto tiempo y devuelve el control al kernel. Sin él, un proceso con un ciclo infinito (como mi EstadoR.java) se quedaría con el procesador para siempre y congelaría la máquina, porque nadie podría quitárselo. Es lo que hace posible la planificación expropiativa.

2. Las tres políticas comparadas con mis números medidos.

Política	Espera promedio	Espera máxima	Quién sale perjudicado
FIFO	___ ms	___ ms	los pedidos cortos que llegan detrás de uno largo (efecto convoy)
SJF	___ ms	___ ms	los pedidos largos (inanición)
Round Robin	(no implementada; del ejercicio a mano: 5.5)		los pedidos largos, por los cambios de contexto

Round Robin solo la calculé a mano (espera 5.5, retorno 9.25 con q=2). Mis mediciones reales son de FIFO y SJF.

3. Qué es la inanición, cómo la provoqué y cómo la resolví. Inanición es cuando un trabajo no se atiende nunca (o casi) porque siempre pasan otros por delante. La provoqué con GeneradorPedidos ... gigante: un pedido 999 de cantidad 50 que entra cuando los dos trabajadores ya están ocupados, seguido de una lluvia de pedidos chicos. Con SJF puro el 999 esperó ___ ms. La resolví con envejecimiento: el "tamaño efectivo" de cada pedido es cantidad - espera/divisor, así que cada segundo de espera lo hace más prioritario. Con divisor ___ el 999 empezó tras ___ ms. (Costo: con un divisor muy agresivo sube la espera promedio, ___ ms.)

4. Relación entre mi planificador de pedidos y el kernel. Mis trabajadores equivalen a los núcleos, la cola de pedidos a la cola de procesos listos y siguiente() al planificador del kernel que decide quién corre. La medida de espera es la misma (tiempo en la cola de listos). La diferencia es que mi planificador no es expropiativo: un pedido que empieza corre hasta terminar, mientras que el kernel puede quitarle el procesador a mitad por el quantum. Y el nice del extra es el equivalente real de mi envejecimiento: ambos cambian la prioridad para repartir el tiempo de forma menos injusta.

### Prueba de apagado con generador hijo y pedidos activos (11 de noviembre de 2026)

Se ejecutó el servidor con una carga de 200 pedidos y se envió `SIGINT` mediante `Ctrl+C` mientras el generador seguía enviando pedidos. La salida observada y compartida durante la prueba se conservó como extracto en `evidencias/senales.txt`.

| Indicador | Resultado observado |
|---|---:|
| Pedidos recibidos antes de la señal | 33 |
| Piezas vendidas al cierre | 72 |
| Señal | `SIGINT` |
| Resultado | Se dejó de aceptar trabajo nuevo, se completaron tareas que ya estaban ejecutándose y se imprimió el resumen final. |

La salida muestra que, después del mensaje de apagado, terminaron los pedidos 32 y 33 que estaban en ejecución, antes de imprimir el resumen. Esto aporta evidencia del drenado de trabajo activo. El resultado corresponde a la carga interrumpida; no significa que se hayan procesado los 200 pedidos solicitados, porque la señal se envió cuando se habían recibido 33.

**Conclusión:** la prueba confirma el cierre ordenado ante `SIGINT` con trabajo concurrente en curso. El servidor deja de aceptar nuevos pedidos y espera a que terminen las tareas activas antes de mostrar el resumen. No se afirma aquí que se hayan procesado pedidos que todavía permanecían en el generador o en la tubería al momento de la señal.

## Semana 10

### Bloque 1 (Cálculo y Tabla)

**1. Retorno promedio de FIFO y SJF:**
*(Recuerda: $\text{Retorno} = \text{Termina} - \text{Llegada}$; como todos llegan en $0$, $\text{Retorno} = \text{Termina}$)*

* **FIFO:** Terminan en $8, 10, 14, 15 \rightarrow (8 + 10 + 14 + 15) / 4 = \mathbf{11.75}$
* **SJF:** Terminan en $1, 3, 7, 15 \rightarrow (1 + 3 + 7 + 15) / 4 = \mathbf{6.5}$

**2. Simulación de Round Robin con Quantum = 2:**

* $t = 0 \to 2$: Corre **P1** (le quedan 6).
* $t = 2 \to 4$: Corre **P2** (le quedan 0 $\rightarrow$ **Termina en 4**).
* $t = 4 \to 6$: Corre **P3** (le quedan 2).
* $t = 6 \to 7$: Corre **P4** (solo dura 1, termina antes del quantum $\rightarrow$ **Termina en 7**).
* $t = 7 \to 9$: Corre **P1** (le quedan 4).
* $t = 9 \to 11$: Corre **P3** (le quedan 0 $\rightarrow$ **Termina en 11**).
* $t = 11 \to 13$: Corre **P1** (le quedan 2).
* $t = 13 \to 15$: Corre **P1** (le quedan 0 $\rightarrow$ **Termina en 15**).

Cálculo por pedido ($\text{Espera} = \text{Retorno} - \text{Duración}$):

* **P1:** Retorno $= 15$, Espera $= 15 - 8 = 7$
* **P2:** Retorno $= 4$, Espera $= 4 - 2 = 2$
* **P3:** Retorno $= 11$, Espera $= 11 - 4 = 7$
* **P4:** Retorno $= 7$, Espera $= 7 - 1 = 6$

Promedios Round Robin:

* **Espera promedio:** $(7 + 2 + 7 + 6) / 4 = 22 / 4 = \mathbf{5.5}$
* **Retorno promedio:** $(15 + 4 + 11 + 7) / 4 = 37 / 4 = \mathbf{9.25}$


| Política | Espera promedio | Retorno promedio | Quién sale perjudicado |
| --- | --- | --- | --- |
| **FIFO** | 8 | 11.75 | Los pedidos cortos que llegan detrás de uno muy largo (efecto convoy, como P2, P3 y P4). |
| **SJF** | 2.75 | 6.5 | Los pedidos largos (como P1), ya que si siguen llegando pedidos cortos pueden sufrir inanición. |
| **Round Robin (q=2)** | 5.5 | 9.25 | Los pedidos largos (P1 y P3) por tener que dividirse en varios turnos y esperar entre rondas, además del costo extra por cambios de contexto. |

---

#### 4. Resultados experimentales: FIFO vs SJF (50 pedidos, 2 trabajadores)

| Métrica | FIFO | SJF |
| :--- | :---: | :---: |
| **Espera promedio** | 2090.88 ms | 1320.88 ms |
| **Espera máxima** | 4724 ms | 4563 ms |
| **Cuál fue el pedido más perjudicado** | Pedido ID 50 (camioneta, cantidad 1) | Pedido ID 16 (bus, cantidad 3) |

**Análisis de resultados:**

* **¿Coincide con lo que calculaste a mano en el bloque 1? Si no, por qué:**
  Sí coincide en el comportamiento fundamental: **SJF reduce drásticamente el tiempo de espera promedio** respecto a FIFO (de 2090.88 ms a 1320.88 ms). La diferencia respecto al ejercicio a mano es que en la simulación real tenemos **2 trabajadores en paralelo** (en vez de 1 solo procesador), los pedidos **no llegan todos en el instante 0** (el generador los envía cada 100 ms), y las duraciones son aleatorias entre 1 y 3 unidades (200 a 600 ms).

* **¿Cuál es el pedido que más esperó con SJF, y cuánto? (Inanición):**
  El pedido que sufrió inanición fue el **Pedido ID 16 (servicio: `bus`, cantidad: `3`)**, que esperó **4563 ms** (más de 4.5 segundos) en la cola. Como es un pedido largo de 3 unidades (600 ms de atención), cada vez que llegaban pedidos cortos de cantidad 1 o 2, SJF los adelantaba en la fila.

* **¿Cuál política dejarías en tu negocio y qué le dirías al cliente que quedó al final?**
  En **Estacionamiento TamuyCaro** dejaría **SJF** porque reduce el tiempo promedio de espera de la mayoría de los clientes y evita que se forme fila en la calle por culpa de un vehículo lento. Al conductor del **bus (Pedido ID 16)** que quedó al final le diría: *"Disculpe la demora; como su unidad requiere maniobra especial y estancia larga de 3 bloques, dimos paso rápido a los autos de entrada/salida exprés para liberar el acceso principal y poder maniobrar su autobús con calma y sin tráfico detrás"*.


## Semana 11 - Memoria virtual y caché

### Antes de la clase

#### 1. Tabla de memoria de mi servidor

| Medida | Valor | Qué significa en mi servidor |
| :--- | :---: | :--- |
| **VmSize** | 4786116 kB (~4.56 GB) | Es el espacio total de direcciones virtuales que la JVM reservó al arrancar (incluyendo el techo máximo del *heap*, pilas de sus 20 hilos y bibliotecas), aunque casi nada esté ocupado en RAM todavía. |
| **VmRSS** | 49012 kB (~47.86 MB) | Es la memoria física real (marcos de RAM) que está ocupando el proceso de `ServidorPedidos` en ese instante (apenas el 0.6% de la RAM del sistema). |
| **Proporción entre los dos** | ~97.65 a 1 (VmRSS es ~1.02% de VmSize) | Por cada megabyte real usado en RAM, la JVM tiene casi 98 MB reservados en su mapa de direcciones virtuales. |
| **Fallos menores (`MINFL`)** | 7104 | Veces que el proceso tocó una página virtual nueva y el kernel se la asignó en RAM física rápidamente sin ir al disco. |
| **Fallos mayores (`MAJFL`)** | 1 | Veces que hubo que traer una página desde el disco (prácticamente nulo: el servidor corre fluido en RAM sin paginar a disco). |

#### 2. ¿Por qué `VmSize` es tanto mayor que `VmRSS` y por qué no es un problema?

Porque **reservar direcciones virtuales no equivale a ocupar RAM física**. Al arrancar, la JVM le pide al kernel un espacio enorme de direcciones virtuales (para el *heap* máximo, metadatos y las pilas de cada hilo) simplemente anotando esos rangos en la tabla de páginas del proceso para garantizar continuidad. Sin embargo, el sistema operativo aplica asignación bajo demanda (*lazy allocation*): solo entrega marcos físicos reales (`VmRSS`) conforme el programa va tocando esas páginas de 4 KB. No es un desperdicio porque el espacio virtual no utilizado no consume ni un byte de RAM física, dejando los 2.5 GiB disponibles de la máquina libres para otros procesos o caché de disco.

#### 3. Dónde vive cada cosa de mi sistema (Estacionamiento TamuyCaro)

| Cosa | Zona | Por qué ahí |
| :--- | :--- | :--- |
| **El HashMap con mi catálogo** | Montón (*Heap*) | Se crea dinámicamente con `new HashMap<>()` y almacena los objetos `Producto` (cajones/servicios de estacionamiento) creados en ejecución; permanece ahí hasta que deje de referenciarse y lo libere el recolector de basura. |
| **La variable local `cantidad` dentro de `vender`** | Pila (*Stack*) | Es un tipo primitivo local (`int`) dentro de un método; vive en la pila privada del hilo trabajador que atiende la venta y se libera automáticamente al terminar el método. |
| **La constante con el nombre de mi negocio** | Datos (*Data / Method Area*) | Al ser `static final String NEGOCIO = "Estacionamiento TamuyCaro"`, está asociada a la clase y no a una instancia; se carga una vez y se libera al finalizar el proceso. |
| **La pila del hilo que atiende el pedido 7** | Pila (*Stack*) | Cada hilo (`trabajador-1`



#### 4. Medición del catálogo en memoria (`VmRSS`)

Comando usado para generar `datos/catalogo_grande.txt` (no incluido en el repositorio por tamaño):
```bash
for i in \$(seq 1 50000); do
  echo "$i;producto$i;$((RANDOM \% 500 + 10)).50;$((RANDOM % 100))"
done > datos/catalogo_grande.txt

```

| Archivo | Productos | VmRSS antes de cargar | VmRSS después | Diferencia | Tiempo de carga |
| --- | --- | --- | --- | --- | --- |
| **`catalogo.txt`** | 10 | 45708 kB | 45952 kB | +244 kB (~0.24 MB) | 3 ms |
| **`catalogo_grande.txt`** | 50000 | 45676 kB | 90992 kB | +45316 kB (~44.25 MB) | 123 ms |

**Análisis de memoria:**

* **Costo de RAM por producto vs tamaño en disco:**
Dividiendo los $45,316\text{ kB}$ ($46,403,584\text{ bytes}$) de incremento en `VmRSS` entre los $50,000$ productos, cada producto cuesta aproximadamente **928 bytes en RAM** (considerando páginas asignadas al heap y metadatos de la JVM), frente a los apenas **~29 bytes** que ocupa cada línea en `catalogo_grande.txt` (`1.4 MB` en disco).
*Por qué ocupa tanto más en memoria:* En disco es solo texto plano secuencial en ASCII/UTF-8. En Java, cada registro requiere la cabecera del objeto `Producto` (12-16 bytes), sus referencias a dos objetos `String` (`id` y `nombre`, cada uno con su propia cabecera de objeto, arreglo interno `byte[]` en UTF-16/Latin1 y atributos), el nodo interno `HashMap.Node` (clave, valor, `hash` y puntero `next` de 32 bytes), además del arreglo de cubetas (*buckets*) del `HashMap` y las páginas de memoria reservadas por el *Garbage Collector*.
* **Capacidad máxima en 2 GB de RAM:**
Descontando los $\sim 45.7\text{ MB}$ base que ocupa la JVM al arrancar, quedan $\sim 2,002\text{ MB}$ ($2,051,476\text{ kB}$) disponibles para datos. A razón de $45,316\text{ kB}$ por cada $50,000$ productos, el servidor podría cachear alrededor de **2,263,500 productos** (~2.26 millones) antes de agotar los 2 GB.


---

## Semana 12

### 1. Tabla de las dos muertes y cómo distinguirlas en la práctica

| Criterio | `OutOfMemoryError` (JVM) | `OOM killer` (Kernel de Linux) |
| --- | --- | --- |
| **Quién mata el proceso** | La propia Máquina Virtual de Java (JVM). | El kernel de Linux (administrador de memoria del SO). |
| **Qué recurso se agotó** | El *heap* asignado a Java (`-Xmx`). | La RAM física total de la máquina (o el límite del *cgroup*/contenedor). |
| **Qué se ve en consola/log** | Excepción `java.lang.OutOfMemoryError: Java heap space` con su *stack trace*. | Solo la palabra `Killed` en la terminal y nada en el log de Java. |
| **Código de salida (`$?`)** | `1` | `137` ($128 + 9$, por recibir la señal `SIGKILL`). |
| **¿Corre el *shutdown hook*?** | Sí alcanza a ejecutarse en la mayoría de casos. | No; `SIGKILL` termina el proceso al instante sin darle oportunidad de guardar resumen. |

**¿Cómo distinguirlas en la práctica? (Comandos):**

1. Revisar el código de salida inmediato tras caer el proceso con `echo $?` (si da `1` fue Java; si da `137` fue `SIGKILL` del kernel).
2. Revisar el log propio del servidor para buscar la excepción `OutOfMemoryError`.
3. Si el proceso desapareció en silencio sin dejar rastro en el log de la aplicación, consultar los mensajes del kernel con:
```bash
dmesg | grep -i -E "killed process|out of memory"

```


Si aparece una línea `Out of memory: Killed process <PID> (java)`, fue el **OOM killer** del kernel.

---

### 2. Análisis de riesgo de tu servidor actual (`Estacionamiento TamuyCaro`)

Revisando el código actual de `PlanificadorPedidos.java`, `GestorInventario.java` y `ServidorPedidos.java`:

| Estructura | ¿Crece sin límite? | Qué pasaría en 6 meses corriendo |
| --- | --- | --- |
| **La cola de pedidos del planificador (`List<Pedido> cola`)** | **Sí** (no tiene tope de capacidad ni contrapresión). | Si los cajeros o sensores de entrada generan más solicitudes de estacionamiento de las que los trabajadores despachan, la lista `cola` crecerá indefinidamente hasta agotar el `-Xmx` de la JVM y provocar un `OutOfMemoryError`. |
| **El catálogo en memoria (`Map<String, Producto> catalogo`)** | **No** (solo se carga una vez al arrancar desde `catalogo.txt` con los lotes/tarifas del estacionamiento). | Mantendría un tamaño fijo y acotado durante los 6 meses (~10 productos/cajones distintos), sin riesgo de fuga. |
| **Lista de hilos trabajadores (`List<Thread> trabajadores`) y contadores atómicos** | **No** (el pool está acotado a un número fijo de trabajadores y los contadores son primitivos `int`/`long`). | No acumulan objetos históricos en memoria; cada `Pedido` atendido deja de referenciarse y es limpiado por el *Garbage Collector*. |

---

### 3. Estrategia elegida para cuando la cola se llene (Dominio: Estacionamiento)

En **Estacionamiento TamuyCaro** la estrategia adecuada cuando el buffer se satura es **`RECHAZAR`** (devolviendo un aviso inmediato de *"Estacionamiento saturado / intente en unos minutos"*).

**Argumento del negocio:**

* **Por qué no `DESCARTAR_VIEJO`:** Un conductor que ya está formado en la pluma de entrada esperando su boleto o asignación de cajón no puede desaparecer silenciosamente de la fila; si descartas el pedido más viejo sin avisar, el cliente se queda atrapado frente a la pluma sin que el sistema lo atienda jamás.
* **Por qué no `BLOQUEAR` indefinidamente:** Bloquear a los productores detiene las cajas/plumas de entrada y genera fila física sobre la vía pública.
* **Por qué `RECHAZAR`:** Es exactamente como funciona un letrero de **"CUPO LLENO"** en un estacionamiento real. Es preferible informarle al cliente de inmediato que el sistema está saturado para que busque otra opción o regrese más tarde, protegiendo la estabilidad del servidor y evitando que colapse para los clientes que ya están adentro.

#### 4. Resultados del buffer acotado (2000 pedidos, capacidad = 50, 2 trabajadores)

| Política | Aceptados | Rechazados | Descartados | Ocupación máxima | Tiempo total |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **`BLOQUEAR`** | 2000 | 0 | 0 | 50 (100%) | 40,655 ms (~40.6 s) |
| **`RECHAZAR`** | 285 | 1715 | 0 | 50 (100%) | 5,672 ms (~5.7 s) |
| **`DESCARTAR_VIEJO`** | 2000 | 0 | 1717 | 50 (100%) | 5,704 ms (~5.7 s) |
| **`Sin límite`** | [PEGA AQUÍ] | 0 | 0 | [PEGA AQUÍ] | [PEGA AQUÍ] |

**Análisis de comportamiento:**

* **¿Por qué `BLOQUEAR` tarda más que las otras dos, y a quién le pasa el problema?**
  `BLOQUEAR` tardó **40.6 segundos** (casi 7 veces más que las otras) porque obliga a los 2 trabajadores a procesar los **2,000 pedidos completos** sin tirar ninguno. El problema de la lentitud se lo pasa directamente al **productor** (`GeneradorPedidos`, es decir, las casetas/plumas de entrada), que se queda bloqueado en `wait()` cada vez que la cola llega a 50, frenando su ritmo de emisión al ritmo real al que los trabajadores despachan vehículos.

* **¿Qué le dirías al cliente cuyo pedido fue rechazado, y qué pasa con el cliente descartado por viejo?**
  * *Al cliente rechazado (`RECHAZAR`):* Se le muestra de inmediato en la pantalla de la pluma o app: *"Estacionamiento TamuyCaro saturado temporalmente (cupo en espera lleno). Por favor intente de nuevo en unos minutos o utilice otra sucursal"*. El cliente recibe una respuesta honesta al instante y no pierde tiempo.
  * *Con el cliente descartado (`DESCARTAR_VIEJO`):* Es el peor escenario para un estacionamiento, porque el conductor que llegó primero y ya estaba esperando turno es borrado silenciosamente de la cola para meter a uno recién llegado; el cliente nunca recibe aviso de rechazo y se queda esperando indefinidamente frente a la barrera.

* **¿Qué capacidad le pondrías a tu buffer en producción y con qué argumento?**
  Le pondría una capacidad de **30 a 50 pedidos en espera** con política **`RECHAZAR`**. En nuestras mediciones, la ocupación máxima alcanzó el **100% (50 lugares en fila)** bajo ráfaga intensa. Poner un buffer gigante (como 1,000 o 5,000) no haría que los trabajadores atiendan más rápido, solo crearía una fila virtual de varios minutos de espera y consumiría RAM innecesaria; con 50 lugares se absorben picos breves de llegada (por ejemplo, cuando termina un evento cercano) y, si se llena, se avisa rápido al cliente antes de que la fila obstruya la calle.

  Aquí tienes la entrada lista en formato Markdown para pegar directamente en `BITACORA.md` (solo rellena los descriptores exactos que te dé `ls -l /proc/$PID_S13/fd` cuando corras el comando):


## Semana 13 - Entrada/salida y llamadas al sistema

### Antes de la clase

#### 1. Explicación del log vacío de la semana 2

Cuando redirigimos la salida de `ServidorPedidos` a un archivo (`> servidor.log 2>&1`), los mensajes tardaban en aparecer o quedaban vacíos al principio debido a los **dos niveles de buffering** existentes:

* **Buffer de la aplicación:** Vive en el espacio de usuario (en el *heap* de Java), manejado por clases como `PrintStream` (`System.out`) o `BufferedWriter`. Se vacía mediante `flush()`, `close()`, al imprimir `\n` (cuando está en modo por líneas) o al llenarse el bloque (típicamente ~8 KB).
* **Caché del kernel:** Vive en el espacio del núcleo del sistema operativo y es administrada por el SO. Recibe los datos cuando el proceso hace la llamada al sistema `write` y los escribe al disco físico después o cuando se invoca `fsync()`.

Cuando `System.out` apunta a una **terminal**, Java opera en modo **por líneas** y hace flush en cada salto de línea (`\n`). Cuando apunta a un **archivo o tubería**, cambia a modo **por bloques** (~8 KB) para reducir llamadas al sistema (`syscall`), que son caras en cantidad. Por ello, las líneas de mi servidor se quedaron retenidas en el **buffer de la aplicación** (en Java) hasta que se llenó el bloque o se cerró/interrumpió el proceso.

#### 2. Descriptores de archivo de mi servidor

Límite de descriptores abiertos (`ulimit -n`): `1024`.

Salida de `ls -l /proc/38776/fd`:

```text
total 0
lrwx------ 1 arso-opossum arso-opossum 64 Nov 30 15:16 0 -> /dev/pts/1
l-wx------ 1 arso-opossum arso-opossum 64 Nov 30 15:16 1 -> /tmp/srv13.log
l-wx------ 1 arso-opossum arso-opossum 64 Nov 30 15:16 2 -> /tmp/srv13.log
lr-x------ 1 arso-opossum arso-opossum 64 Nov 30 15:16 3 -> /usr/lib/jvm/java-21-openjdk-amd64/lib/modules
```

* **Descriptor `0` (`stdin`):** Entrada estándar (`System.in`), apuntando a la pseudo-terminal `/dev/pts/1` (por eso al correrlo en segundo plano sin entrada redirigida quedó suspendido esperando entrada de `tty`).
* **Descriptor `1` (`stdout`):** Salida estándar (`System.out`), redirigida con permiso de escritura (`l-wx------`) a `/tmp/srv13.log`.
* **Descriptor `2` (`stderr`):** Salida de errores (`System.err`), redirigida con `2>&1` al mismo archivo `/tmp/srv13.log`.
* **Descriptor `3`:** Archivo de módulos base de la JVM (`/usr/lib/jvm/java-21-openjdk-amd64/lib/modules`), abierto en modo solo lectura (`lr-x------`) por el runtime de Java 21 para cargar clases estándar del sistema.

#### 3. Decisión de buffering por tipo de dato (Estacionamiento TamuyCaro)

| Qué escribe mi servidor | ¿Se puede perder si se apaga la máquina? | Buffer o flush inmediato? |
| :--- | :---: | :--- |
| **El log de actividad** | **Sí.** Perder las últimas líneas de traza ante un corte de luz repentino no afecta la operación del estacionamiento ni el cobro al cliente. | **Buffer por bloques / diferido.** Prioriza reducir llamadas al sistema `write` y mantener el rendimiento; es aceptable perder los últimos registros no vaciados si ocurre un apagón. |
| **El recibo de una venta** | **No.** El cliente necesita su comprobante/folio de ingreso o pago y perderlo genera problemas de cobro, aclaración o control de caja. | **Flush inmediato** (y persistencia al generar el comprobante). La seguridad del dato del cliente pesa más que el ahorro de unas cuantas llamadas al sistema. |
| **El descuento del inventario** | **No.** Si se descuenta un cajón, espacio o pensión en memoria y se cae el servidor antes de persistir, se pierden datos de disponibilidad o contabilidad. | **Flush inmediato / escritura segura al confirmar la operación.** Garantiza que el estado de ocupación del estacionamiento no quede desfasado tras un fallo de energía. |