import java.util.concurrent.CountDownLatch;

public class PruebaBloqueo {
    static final Object INVENTARIO = new Object();
    static final Object LOG = new Object();
    static final CountDownLatch ambosCandadosTomados = new CountDownLatch(2);

    public static void main(String[] args) throws InterruptedException {
        System.out.println("PID " + ProcessHandle.current().pid());

        Thread cajero1 = new Thread(() -> {
            synchronized (INVENTARIO) {
                System.out.println("cajero-1: tomo INVENTARIO");
                ambosCandadosTomados.countDown();
                esperarAmbos();
                System.out.println("cajero-1: quiero LOG");
                synchronized (LOG) {
                    System.out.println("cajero-1: tengo ambos (no debería llegar)");
                }
            }
        }, "cajero-1");

        Thread cajero2 = new Thread(() -> {
            synchronized (LOG) {
                System.out.println("cajero-2: tomo LOG");
                ambosCandadosTomados.countDown();
                esperarAmbos();
                System.out.println("cajero-2: quiero INVENTARIO");
                synchronized (INVENTARIO) {
                    System.out.println("cajero-2: tengo ambos (no debería llegar)");
                }
            }
        }, "cajero-2");

        cajero1.start();
        cajero2.start();
        System.out.println("Los dos hilos iniciaron; espera el deadlock intencional.");
    }

    private static void esperarAmbos() {
        try {
            ambosCandadosTomados.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
