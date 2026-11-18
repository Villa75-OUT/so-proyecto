import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class ServidorPedidos {
    static final String NEGOCIO = "Estacionamiento TamuyCaro";
    static final AtomicInteger piezasVendidas = new AtomicInteger(0);
    static final AtomicInteger enProceso = new AtomicInteger(0);
    static final Object bloqueoEnvio = new Object();
    static volatile boolean apagando = false;
    static boolean resumenImpreso = false;
    static int contador = 0;

    static PlanificadorPedidos.Politica politica = PlanificadorPedidos.Politica.FIFO;
    static PlanificadorPedidos planificador;
    static List<Thread> trabajadores = new ArrayList<>();
    static Process generador;

    public static void main(String[] args) {
        int cuantos = -1; // -1 indica que leera de System.in (tuberia)

        for (String arg : args) {
            if (arg.equalsIgnoreCase("SJF")) {
                politica = PlanificadorPedidos.Politica.SJF;
            } else if (arg.equalsIgnoreCase("FIFO")) {
                politica = PlanificadorPedidos.Politica.FIFO;
            } else {
                try {
                    cuantos = Integer.parseInt(arg);
                } catch (NumberFormatException ignored) {}
            }
        }

        planificador = new PlanificadorPedidos(politica);
        iniciarTrabajadores(2);

        Runtime.getRuntime().addShutdownHook(new Thread(
            ServidorPedidos::apagar, "apagado"));

        registrar("Servidor de " + NEGOCIO + " listo. PID "
                + ProcessHandle.current().pid() + " | Politica: " + politica);

        try {
            if (cuantos > 0) {
                registrar("Iniciando generador hijo para producir " + cuantos + " pedidos.");
                recibirDelGenerador(cuantos);
            } else {
                recibirDeEntradaEstandar();
            }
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

    static void iniciarTrabajadores(int cantidad) {
        for (int i = 0; i < cantidad; i++) {
            final int id = i + 1;
            Thread t = new Thread(() -> {
                while (true) {
                    try {
                        Pedido p = planificador.siguiente(); // se bloquea si no hay
                        enProceso.incrementAndGet();
                        try {
                            atender(p, id);
                        } finally {
                            enProceso.decrementAndGet();
                        }
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }, "trabajador-" + id);
            t.start();
            trabajadores.add(t);
        }
    }

    static void recibirDeEntradaEstandar() throws IOException {
        try (BufferedReader tuberia = new BufferedReader(
                new InputStreamReader(System.in))) {
            String linea;
            while (!apagando && (linea = tuberia.readLine()) != null) {
                if (!linea.trim().isEmpty()) {
                    enviarPedido(linea.trim());
                }
            }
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
            if (apagando) {
                return;
            }
            String[] partes = linea.split(";", -1);
            if (partes.length != 3 || partes[0].trim().isEmpty()
                    || partes[1].trim().isEmpty()) {
                registrar("Línea ignorada por formato inválido: " + linea);
                return;
            }
            int cantidad;
            try {
                cantidad = Integer.parseInt(partes[2].trim());
            } catch (NumberFormatException e) {
                registrar("Línea ignorada: la cantidad no es un entero: " + linea);
                return;
            }

            int numero = ++contador;
            Pedido pedido = new Pedido(partes[0].trim(), partes[1].trim(), cantidad);
            planificador.encolar(pedido);
            registrar("Recibido el pedido " + numero + " (en cola: "
                    + planificador.pendientes() + ")");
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
        }

        esperarTrabajos();
        imprimirResumen();
    }

    static void finalizarNormalmente() {
        synchronized (bloqueoEnvio) {
            apagando = true;
        }
        esperarTrabajos();
        imprimirResumen();
    }

    static void esperarTrabajos() {
        while (planificador != null && (planificador.pendientes() > 0 || enProceso.get() > 0)) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        for (Thread t : trabajadores) {
            t.interrupt();
        }
        for (Thread t : trabajadores) {
            try {
                t.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    static synchronized void imprimirResumen() {
        if (resumenImpreso) return;
        resumenImpreso = true;
        registrar("Resumen final:");
        registrar("  Politica: " + politica);
        registrar("  Pedidos recibidos: " + contador);
        registrar("  Pedidos atendidos: " + planificador.getAtendidos());
        registrar("  Piezas vendidas: " + piezasVendidas.get());
        registrar(String.format("  Espera promedio: %.2f ms", planificador.esperaPromedio()));
        registrar("  Espera maxima: " + planificador.getEsperaMaxima() + " ms");
        registrar("  Pedido mas perjudicado: " + planificador.getPedidoMasPerjudicado());
        registrar("Servidor apagado.");
    }

    static void atender(Pedido pedido, int idTrabajador) {
        String nombreHilo = "trabajador-" + idTrabajador;
        registrar(nombreHilo + " empieza a atender " + pedido);
        try {
            Thread.sleep(200L * pedido.getCantidad());
            piezasVendidas.addAndGet(pedido.getCantidad());
            registrar(nombreHilo + " procesó con éxito " + pedido);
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