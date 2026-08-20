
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
1. Aplicacion: Revisa los espacios dispoibles, verifica si existe, genera el boleto y guarda el acceso.
1. DB: Almacena los vehiculos ingresados y el tiempo de vida de cada boleto.

