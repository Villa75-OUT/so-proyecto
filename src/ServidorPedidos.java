import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class ServidorPedidos {
    static final String NEGOCIO = "Estacionamiento TamuyCaro";
    static final AtomicInteger piezasVendidas = new AtomicInteger(0);
    static final Object bloqueoEnvio = new Object();
    static volatile boolean apagando = false;
    static boolean resumenImpreso = false;
    static int contador = 0;
    static ExecutorService pool;
    static Process generador;

    static class Pedido {
        private final String id;
        private final String producto;
        private final int cantidad;

        Pedido(String id, String producto, int cantidad) {
            this.id = id;
            this.producto = producto;
            this.cantidad = cantidad;
        }

        @Override
        public String toString() {
            return "Pedido { ID: " + id + " | Producto: " + producto
                    + " | Cantidad: " + cantidad + " }";
        }
    }

    public static void main(String[] args) {
        int cuantos = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        pool = Executors.newFixedThreadPool(4);

        Runtime.getRuntime().addShutdownHook(new Thread(
            ServidorPedidos::apagar, "apagado"));

        registrar("Servidor de " + NEGOCIO + " listo. PID "
                + ProcessHandle.current().pid());
        registrar("Iniciando generador hijo para producir " + cuantos + " pedidos.");

        try {
            recibirDelGenerador(cuantos);
        } catch (IOException e) {
            if (!apagando) {
                registrar("Error al leer la tubería: " + e.getMessage());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            registrar("El hilo principal fue interrumpido.");
        } finally {
            finalizarNormalmente();
        }
    }

    static void recibirDelGenerador(int cuantos)
            throws IOException, InterruptedException {
        String java = System.getProperty("java.home") + "/bin/java";
        String classpath = System.getProperty("java.class.path");
        ProcessBuilder pb = new ProcessBuilder(java, "-cp", classpath,
                "GeneradorPedidos", String.valueOf(cuantos));
        generador = pb.start();
        registrar("Generador lanzado como proceso hijo. PID " + generador.pid());

        try (BufferedReader tuberia = new BufferedReader(
                new InputStreamReader(generador.getInputStream()))) {
            String linea;
            while (!apagando && (linea = tuberia.readLine()) != null) {
                if (!linea.trim().isEmpty()) {
                    enviarPedido(linea.trim());
                }
            }
        }

        int salida = generador.waitFor();
        if (!apagando) {
            registrar("El generador terminó con código " + salida);
        }
    }

    static void enviarPedido(String linea) {
        synchronized (bloqueoEnvio) {
            if (apagando || pool.isShutdown()) {
                return;
            }
            String[] partes = linea.split(";", -1);
            if (partes.length != 3 || partes[0].trim().isEmpty()
                    || partes[1].trim().isEmpty()) {
                registrar("Línea ignorada por formato inválido: " + linea);
                return;
            }
            try {
                Integer.parseInt(partes[2].trim());
            } catch (NumberFormatException e) {
                registrar("Línea ignorada: la cantidad no es un entero: " + linea);
                return;
            }

            int numero = ++contador;
            pool.submit(() -> atender(linea, numero));
            registrar("Recibido el pedido " + numero + ". Hilos activos: "
                    + Thread.activeCount());
        }
    }

    static void apagar() {
        synchronized (bloqueoEnvio) {
            if (apagando) {
                return;
            }
            apagando = true;
            registrar("Señal de apagado recibida. No se aceptan pedidos nuevos.");
            if (generador != null && generador.isAlive()) {
                generador.destroy();
            }
            if (pool != null) {
                pool.shutdown();
            }
        }

        esperarTrabajos();
        imprimirResumen();
    }

    static void finalizarNormalmente() {
        synchronized (bloqueoEnvio) {
            apagando = true;
            if (pool != null && !pool.isShutdown()) {
                pool.shutdown();
            }
        }
        esperarTrabajos();
        imprimirResumen();
    }

    static void esperarTrabajos() {
        if (pool == null) return;
        try {
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                registrar("Tiempo agotado: se fuerza el cierre de tareas pendientes.");
                pool.shutdownNow();
                pool.awaitTermination(2, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    static synchronized void imprimirResumen() {
        if (resumenImpreso) return;
        resumenImpreso = true;
        registrar("Resumen final:");
        registrar("  Pedidos recibidos: " + contador);
        registrar("  Piezas vendidas: " + piezasVendidas.get());
        registrar("Servidor apagado.");
    }

    static void atender(String linea, int numero) {
        String nombreHilo = Thread.currentThread().getName();
        registrar(nombreHilo + " empieza a atender pedido " + numero + ": " + linea);
        String[] partes = linea.split(";");
        try {
            Pedido pedido = new Pedido(partes[0].trim(), partes[1].trim(),
                    Integer.parseInt(partes[2].trim()));
            Thread.sleep(250);
            piezasVendidas.addAndGet(pedido.cantidad);
            registrar(nombreHilo + " procesó con éxito " + pedido);
        } catch (NumberFormatException e) {
            registrar(nombreHilo + " ERROR: cantidad inválida.");
        } catch (InterruptedException e) {
            registrar(nombreHilo + " fue interrumpido.");
            Thread.currentThread().interrupt();
        }
    }

    static void registrar(String mensaje) {
        String hora = LocalTime.now().format(
                DateTimeFormatter.ofPattern("HH:mm:ss.SSS"));
        System.out.println("[" + hora + "] " + mensaje);
    }
}