# Bitácora del proyecto

## Semana 1 - Encuadre y configuración del entorno

### Antes de la clase

Se instala WSL con mediano exito y se instala JAVA


| PID | PPID | STAT | Qué creo que es y por qué está en ese estado |
|:---:|:----:|:----:|----------------------------------------------|
| 250 | 1 | Ss | Es una instancia secundaria de init. Está en estado durmiente (`S`) porque esta espenado iniciar algo|
| 251 | 250 | S | Es la shell de bash del usuario. y esta durmiendo (`S`) esperando la entrada del usuario (teclado/comandos en la terminal). |
| 4 | 1 | Sl | Es el servicio de sistema de archivos `plan9`. Está durmiente (`S`) esperando alguna peticion y corre en varios hilos |

### Datos del Proceso (`ps`)

  PID  PPID STAT %CPU %MEM      ELAPSED CMD
 1801  1274 Sl    1.0  0.5        00:27 java ServidorPedidos

 1. Identificadores del Proceso (PID, PPID y Proceso Padre)
PID : 1801

Identificador único asignado por el kernel al proceso ServidorPedidos.

PPID: 1274

Identificador del proceso creador/padre.

Quién es el padre:

Corresponde al shell interactivo (por ejemplo, bash o zsh) o la sesión de terminal desde la cual se ejecutó la orden java ServidorPedidos.

2. Estado del Proceso (STAT: Sl)
El proceso se encuentra en estado Sl:

S (Interruptible Sleep / Reposo interrumpible):
El proceso se encuentra en espera de un temporizador o evento externo. Está en este estado debido a la instrucción Thread.sleep(5000), la cual suspende el hilo y cede voluntariamente la CPU al planificador del sistema operativo (evitando mantenerse en estado R / Running mediante espera activa).

l (Multi-threaded):
Indica que el proceso cuenta con múltiples hilos creados y gestionados por la Máquina Virtual de Java

3. Uso de CPU (%CPU: 1.0%)
Uso reportado: 1.0%

#### Preguntas sobre la raíz del árbol:

**1. ¿El proceso con PID 1, quién es y qué PPID tiene? (Explica qué significa el número en su columna PPID):**
El proceso con PID 1 es `/init`. Su **PPID es 0**, lo cual significa que no tiene un proceso padre en el espacio de usuario; el número `0` representa directamente al núcleo o kernel del sistema operativo.

**2. ¿Por qué ese proceso es el único que no pudo ser creado por otro proceso?**
Durante la cadena de arranque, el hardware ejecuta el gestor de arranque, el cual carga e inicializa el kernel en la memoria RAM. Al finalizar su propia configuración, el kernel monta el sistema de archivos raíz y crea manualmente el proceso con PID 1 en espacio de usuario. Al no existir ningún otro proceso previo en ejecución, no pudo ser creado mediante una llamada `fork()` estándar de otro proceso.

| Campo | Qué es | Valor |
| :--- | :--- | :--- |
| **Name** | El nombre del ejecutable. Ojo: no dice `ServidorPedidos` | `java` |
| **State** | El mismo estado que viste en `ps`, pero con su nombre completo | `S (sleeping)` |
| **Pid / PPid** | Los que ya conoces | `118` / `30` |
| **Threads** | Cuántos hilos tiene. Te va a sorprender el número | `18` |
| **VmSize** | Memoria virtual que pidió | `4857256 kB` |
| **VmRSS** | Memoria física que de verdad está ocupando | `40308 kB` |

### Semana 3 

**¿Qué es el cambio de contexto y por qué el descriptor de proceso tiene que guardar los registros del CPU?**

El cambio de contexto es el momento en que el SO le quita el CPU a un proceso para dárselo a otro. Como el CPU solo puede ejecutar una instrucción a la vez, el SO reparte el tiempo entre todos los procesos activos, deteniéndolos y reanudándolos y asi parece que todos andan funcionando "al mismo tiempo".

El problema es que un proceso no se detiene en un punto limpio: se detiene a media instrucción, con valores específicos en cada registro del CPU. Si el SO no guardara exactamente ese estado antes de quitarle el CPU, al reanudarlo más tarde el proceso no sabría en qué paso iba ni con qué datos estaba trabajando: sería como cerrar un libro sin marcar la página. Por eso el descriptor guarda una copia exacta de los registros: para poder restaurarlos y que el proceso continúe como si nunca lo hubieran interrumpido.

 Pregunta | Qué respondería mi servidor |
|---|---|
| ¿Qué PID crees que tienes? | PID 1. Dentro de su namespace de PID no ve el resto de los procesos del host; el kernel le da una numeración propia que empieza desde 1, aunque afuera tenga otro PID real. |
| ¿Cuántos procesos hay en la máquina? | Solo se ve a sí mismo. Un `ps -ef` dentro del contenedor mostraría uno o muy pocos procesos, no los cientos que sí existen en el host. |
| ¿Qué pasa si pide 400 MB de memoria? | El cgroup se lo niega: como el límite es 256 MB, al intentar reservar más el kernel falla la asignación o lo mata, sin importar cuánta RAM libre tenga la máquina real. |

### Avance del proyecto

Se agregan las carpetas y archivos principales del proyecto


### Avance del proyecto 19 / 08 / 2026

Dominio: Estacionamiento

Que se pide?: Solicitud para un cajon disponible y se Obtiene la informacion de cajones libres

Porque no puede tocar el disco?: No puede dejar que cualquiera toque el disco para evitar la corrupcion de datos del mismo y que no choque por accesos simultaneos
el unico que puede hacer esto es la interfaz que recibe las solicitudes, valida si son correctas y gestiona los Datos

#Capas del Sistema

1. Presentacion: Pantalla de la entrada del estacionamiento donde se pide un boleto de acceso.
2. Aplicacion: Revisa los espacios dispoibles, verifica si existe, genera el boleto y guarda el acceso.
3. DB: Almacena los vehiculos ingresados y el tiempo de vida de cada boleto.


###Mapa del servidor

|Unidad|Que hara el servidor|Que se rompe en el SO si no funciona|
|------|--------------------|------------------------------------|
|U1    |Inicia el servicio base para gestionar las entradas y salidas del estacionamiento|El sistema nunca arranca y no se registra a ningun usuario|
|U2    |Atiende los accesos y lleva un registro de los cajones de estacionamiento|el sistema falla y dos Autos intentan usar el mismo cajon, generando una sobreventa|
|U3    |Mantiene en ram el estado de los estacionamientos para responder mas rapidamente|Cuellos de botella al intentar acceder a la base de datos desde el almacenamiento lento|
|U4    |Se comunica con impresoras de boletos y Plumas de acceso | Los conductores no tienen acceso a los boletos y las plumas nunca se abren|
|U5    |Guarda en disco el registro permanente de vehiculos y boletos vendidos|Si el sistema se apaga se pierde el registro de lo que se encuentra dentro y el dinero generadoe n ese dia|
|U6    |Escucha y procesa los pagos de redes remotas como apps en los celulares de los clientes|Quedan incomunicadas las cajas de cobro y los accesos ya pagados no se pueden acceder|
