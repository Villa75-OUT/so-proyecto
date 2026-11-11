public class PruebaCarrera {
    public static void main(String[] args) throws InterruptedException {
        String producto = "paracetamol";
        int existenciaInicial = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        int cajeros = args.length > 1 ? Integer.parseInt(args[1]) : 1000;
        if (existenciaInicial < 0 || cajeros <= 0)
            throw new IllegalArgumentException("Existencia >= 0 y cajeros > 0");

        GestorInventario inventario = new GestorInventario();
        inventario.agregar(producto, existenciaInicial);
        Thread[] hilos = new Thread[cajeros];
        for (int i = 0; i < cajeros; i++)
            hilos[i] = new Thread(() -> inventario.vender(producto, 1), "cajero-" + (i + 1));

        for (Thread h : hilos) h.start();
        for (Thread h : hilos) h.join();

        int confirmadas = inventario.getVentasConfirmadas();
        int rechazadas = inventario.getVentasRechazadas();
        int finalStock = inventario.existencia(producto);
        System.out.println("Existencia inicial: " + existenciaInicial);
        System.out.println("Solicitudes/hilos:  " + cajeros);
        System.out.println("Ventas confirmadas: " + confirmadas);
        System.out.println("Ventas rechazadas: " + rechazadas);
        System.out.println("Existencia final:   " + finalStock);
        System.out.println("Total solicitudes:  " + (confirmadas + rechazadas));
        System.out.println("CUADRA:             " + (existenciaInicial - confirmadas == finalStock));
    }
}