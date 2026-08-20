| Unidad | Qué hará mi servidor | Qué se rompe si el SO no me lo da |
| :--- | :--- | :--- |
| **U1 Perspectivas** | Inicia el servicio base para gestionar las entradas y salidas del estacionamiento. | El sistema nunca arranca; las plumas de acceso quedan inoperables. |
| **U2 Procesos** | Atiende múltiples plumas de acceso y cajeros simultáneamente sincronizando la ocupación de cajones. | Ocurre una condición de carrera: dos autos intentan ocupar el mismo cajón y se sobrevende el estacionamiento. |
| **U3 Memoria** | Mantiene en RAM el estado actual del mapa de cajones y autos activos para responder al instante. | Cuellos de botella y lentitud extrema en las barreras al tener que consultar todo desde almacenamiento lento. |
| **U4 Entrada/Salida** | Se comunica con la impresora de boletos, el lector de códigos y los sensores de las plumas vehiculares. | Los conductores no pueden imprimir boletos, no se leen los tickets y las barreras no abren. |
| **U5 Archivos** | Guarda en disco el registro permanente de boletos, cobros y el historial de vehículos ingresados. | Si el sistema se apaga o falla, se pierde el conteo de autos dentro y el registro de dinero cobrado. |
| **U6 Red** | Escucha y procesa solicitudes de terminales de pago remotas y apps móviles de usuarios. | Quedan incomunicadas las cajas de cobro y los accesos automatizados con el servidor central. |
