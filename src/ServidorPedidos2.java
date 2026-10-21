import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ServidorPedidos2 {

    // Nombre del negocio
    static final String NEGOCIO = "Estacionamiento TamuyCaro";
    
    // Variables de control y contadores a nivel de clase
    static volatile boolean apagando = false;
    static int contador = 0;
    static Scanner entrada;
    static ExecutorService pool;

    // Inventario compartido entre todos los hilos
    static GestorInventario inventario = new GestorInventario();

    // Registro de pedidos confirmados para comprobar descuadres
    static final List<Pedido> confirmados = new ArrayList<>();

    static class Pedido {
        private String id;
        private String producto;
        private int cantidad;
        private String estado;

        public Pedido(String id, String producto, int cantidad) {
            this.id = id;
            this.producto = producto;
            this.cantidad = cantidad;
            this.estado = "PENDIENTE";
        }

        public String getId() { return id; }
        public String getProducto() { return producto; }
        public int getCantidad() { return cantidad; }
        public String getEstado() { return estado; }
        public void setEstado(String estado) { this.estado = estado; }

        @Override
        public String toString() {
            return "Pedido { ID: " + id + " | Producto: " + producto + " | Cantidad: " + cantidad + " | Estado: " + estado + " }";
        }
    }

    public static void main(String[] args) {

        long pid = ProcessHandle.current().pid();
        registrar("Servidor de " + NEGOCIO + " listo. PID " + pid);

        // 1. CARGA DEL INVENTARIO DESDE ARCHIVO (Funcionalidad integrada del 2do código)
        try {
            inventario.cargarDesde("datos/catalogo.txt");
            registrar("Inventario cargado exitosamente desde datos/catalogo.txt");
        } catch (Exception e) {
            registrar("ADVERTENCIA: No se pudo cargar datos/catalogo.txt: " + e.getMessage());
        }

        registrar("Escribe pedidos con el formato ID;PRODUCTO;CANTIDAD");

        // Instanciar el pool de hilos fijo (ExecutorService)
        pool = Executors.newFixedThreadPool(4);

        // Registro del mecanismo de apagado ordenado (ShutdownHook)
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {

            apagando = true;
            registrar("Señal de apagado recibida. No se aceptan pedidos nuevos.");

            // Drenar operaciones en curso en el pool
            if (pool != null) {
                pool.shutdown(); // Deja de aceptar tareas nuevas
                try {
                    if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                        registrar("Tiempo de espera agotado. Forzando cierre...");
                        pool.shutdownNow(); 
                    }
                } catch (InterruptedException e) {
                    pool.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }

            // Mostrar el resumen de inventarios y descuadres al apagar
            mostrarResumen();

            // Cierre de recursos
            if (entrada != null) {
                entrada.close();
            }
            
            registrar("Servidor apagado ordenadamente.");
        }, "apagado"));

        // Lectura opcional de FIFO en caso de pasar el argumento --fifo
        File archivoFifo = new File("datos/cajero.pipe");
        if (args.length > 0 && args[0].equals("--fifo") && archivoFifo.exists()) {
            procesarFifo(archivoFifo);
        }

        // Bucle principal de entrada desde consola o estándar
        entrada = new Scanner(System.in);
        while (!apagando && entrada.hasNextLine()) {

            String linea = entrada.nextLine().trim();
            if (linea.isEmpty()) continue;
            if (linea.equalsIgnoreCase("bye") || linea.equalsIgnoreCase("salir")) break;

            procesarLineaPedido(linea);
        }

        if (!apagando) {
            // Apagado limpio si el ciclo termina de forma normal (ej. comando 'bye' o Fin de Archivo)
            pool.shutdown();
            try {
                pool.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {}

            mostrarResumen();

            if (entrada != null) {
                entrada.close();
            }
        }
    }

    private static void procesarLineaPedido(String linea) {
        contador++;
        final String pedido = linea;
        final int numero = contador;

        // Enviamos la tarea al pool de hilos
        pool.submit(() -> atender(pedido, numero));

        registrar("Recibido el pedido " + numero + ". Hilos activos aprox: " + Thread.activeCount());
    }

    static void atender(String linea, int numero) {

        String nombreHilo = Thread.currentThread().getName();
        registrar(nombreHilo + " empieza a atender pedido #" + numero + ": " + linea);

        String[] partes = linea.split(";", -1);
        Pedido pedidoActual = null;
        
        if (partes.length == 3) {
            try {
                String id = partes[0].trim();
                String producto = partes[1].trim();
                int cantidad = Integer.parseInt(partes[2].trim());

                if (producto.isEmpty() || cantidad <= 0) {
                    registrar(nombreHilo + " ERROR: Producto vacío o cantidad no válida.");
                    return;
                }

                pedidoActual = new Pedido(id, producto, cantidad);
            } catch (NumberFormatException e) {
                registrar(nombreHilo + " ERROR: La cantidad debe ser un número entero.");
                return;
            }
        } else {
            registrar(nombreHilo + " ERROR: Formato inválido. Use ID;PRODUCTO;CANTIDAD.");
            return;
        }

        // Intentar realizar la venta en el inventario
        boolean vendido = inventario.vender(
                pedidoActual.getProducto(),
                pedidoActual.getCantidad()
        );

        if (vendido) {
            pedidoActual.setEstado("CONFIRMADO");
            synchronized (confirmados) {
                confirmados.add(pedidoActual);
            }
        } else {
            pedidoActual.setEstado("RECHAZADO");
        }

        // Simulación de latencia de trabajo
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            registrar(nombreHilo + " fue interrumpido");
            return;
        }

        registrar(nombreHilo + " procesó: " + pedidoActual.toString());
    }

    static void mostrarResumen() {

        registrar("===== RESUMEN DE OPERACIÓN =====");
        registrar("Pedidos recibidos: " + contador);
        registrar("Confirmados según inventario: " + inventario.getVentasConfirmadas());
        registrar("Rechazados según inventario: " + inventario.getVentasRechazadas());
        
        synchronized (confirmados) {
            registrar("Confirmados registrados en lista: " + confirmados.size());

            // Agrupar unidades vendidas por producto
            Map<String, Integer> unidadesConfirmadas = new HashMap<>();
            for (Pedido pedido : confirmados) {
                unidadesConfirmadas.merge(pedido.getProducto(), pedido.getCantidad(), Integer::sum);
            }

            registrar("===== INVENTARIO FINAL Y COMPROBACIÓN DE DESCUADRES =====");

            try (BufferedReader lector = new BufferedReader(new FileReader("datos/catalogo.txt"))) {
                String linea;
                while ((linea = lector.readLine()) != null) {
                    String[] campos = linea.split(";");
                    if (campos.length < 4) continue;

                    String producto = campos[1].trim();
                    int inicial = Integer.parseInt(campos[3].trim());
                    int vendido = unidadesConfirmadas.getOrDefault(producto, 0);
                    int esperado = inicial - vendido;
                    int real = inventario.existencia(producto);

                    registrar(producto
                            + " | Inicial: " + inicial
                            + " | Confirmado: " + vendido
                            + " | Esperado: " + esperado
                            + " | Real: " + real
                            + " | Descuadre: " + (real - esperado));
                }
            } catch (Exception e) {
                registrar("Error al leer el catálogo para el resumen: " + e.getMessage());
            }
        }
    }

    private static void procesarFifo(File archivoFifo) {
        try (BufferedReader fifo = new BufferedReader(new FileReader(archivoFifo))) {
            String linea;
            while (!apagando && (linea = fifo.readLine()) != null) {
                if (!linea.trim().isEmpty()) {
                    procesarLineaPedido(linea.trim());
                }
            }
        } catch (Exception e) {
            registrar("Error leyendo tubería FIFO: " + e.getMessage());
        }
    }

    // Lanza al generador de procesos como hijo y lee pedidos por tubería
    static void recibirDelGenerador(int cuantos) throws Exception {

        ProcessBuilder pb = new ProcessBuilder("java", "-cp", "bin", "GeneradorPedidos", String.valueOf(cuantos));
        pb.redirectErrorStream(true);

        Process hijo = pb.start();
        registrar("Generador lanzado con PID " + hijo.pid());

        try (BufferedReader tuberia = new BufferedReader(new InputStreamReader(hijo.getInputStream()))) {
            String linea;
            while ((linea = tuberia.readLine()) != null) {
                if (linea.contains(";")) {
                    procesarLineaPedido(linea.trim());
                } else {
                    registrar("Mensaje del generador: " + linea);
                }
            }
        }

        int salida = hijo.waitFor();
        registrar("El generador terminó con código " + salida);
    }

    static void registrar(String mensaje) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS"));
        System.out.println("[" + hora + "] " + mensaje);
    }
}