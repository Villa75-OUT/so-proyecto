# Bitácora del proyecto

## Semana 1 - Encuadre y configuración del entorno

### Antes de la clase

Se instala WSL con mediano exito y se instala JAVA

### Avance del proyecto

Se agregan las carpetas y archivos principales del proyecto


###

Avance del proyecto 19 / 08 / 2026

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
