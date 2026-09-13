import java.util.Scanner;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ServidorPedidos {

    // TODO completado: Nombre del negocio
    static final String NEGOCIO = "Estacionamiento TamuyCaro";


    static class Pedido {
        private String id;
        private String producto;
        private int cantidad;

        public Pedido(String id, String producto, int cantidad) {
            this.id = id;
            this.producto = producto;
            this.cantidad = cantidad;
        }

        @Override
        public String toString() {
            return "Pedido { ID: " + id + " | Producto: " + producto + " | Cantidad: " + cantidad + " }";
        }
    }

    public static void main(String[] args) {

        long pid = ProcessHandle.current().pid();
        registrar("Servidor de " + NEGOCIO + " listo. PID " + pid);
        registrar("Escribe pedidos con el formato ID,PRODUCTO,CANTIDAD");

        Scanner entrada = new Scanner(System.in);
        int contador = 0;

        while (entrada.hasNextLine()) {

            String linea = entrada.nextLine().trim();
            if (linea.isEmpty()) continue;
            if (linea.equals("bye")) break;

            contador++;
            final String pedido = linea;
            final int numero = contador;

            Thread hilo = new Thread(() -> atender(pedido, numero));
            hilo.setName("pedido-" + numero);
            hilo.start();

            registrar("Recibido el pedido " + numero + ". Hilos vivos: "
                      + Thread.activeCount());
        }

        registrar("Servidor detenido tras " + contador + " pedidos");
        entrada.close();
    }

    static void atender(String linea, int numero) {

        String nombreHilo = Thread.currentThread().getName();
        registrar(nombreHilo + " empieza a atender: " + linea);

        // TODO completado: Dividir la línea y construir el objeto Pedido
        String[] partes = linea.split(",");
        Pedido pedidoActual = null;
        
        if (partes.length == 3) {
            try {
                String id = partes[0].trim();
                String producto = partes[1].trim();
                int cantidad = Integer.parseInt(partes[2].trim());
                pedidoActual = new Pedido(id, producto, cantidad);
            } catch (NumberFormatException e) {
                registrar(nombreHilo + " ERROR: La cantidad debe ser un número entero.");
                return;
            }
        } else {
            registrar(nombreHilo + " ERROR: Formato inválido. Use ID,PRODUCTO,CANTIDAD.");
            return;
        }

        // Simulamos que atender cuesta trabajo
        try {
            Thread.sleep(900000);
        } catch (InterruptedException e) {
            registrar(nombreHilo + " fue interrumpido");
            return;
        }

        // TODO : Imprimir el pedido usando el método toString()
        registrar(nombreHilo + " procesó con éxito el " + pedidoActual.toString());
        registrar(nombreHilo + " terminó");
    }

    static void registrar(String mensaje) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS"));
        System.out.println("[" + hora + "] " + mensaje);
    }
}