// GeneradorPedidos.java - simula a un cajero que manda pedidos

import java.util.Random;


public class GeneradorPedidos {

    public static void main(String[] args) {

        if (args.length < 1) {
            System.err.println("Uso: java GeneradorPedidos <cantidad_de_pedidos>");
            return;
        }

        int cuantos = Integer.parseInt(args[0]);

        String[] servicios = {"auto", "moto", "camioneta", "bus", "valet"};
        Random random = new Random();

        for (int i = 1; i <= cuantos; i++) {
            String servicio = servicios[random.nextInt(servicios.length)];
            int cantidad = random.nextInt(3) + 1; // ej: 1 a 3 cajones/horas
            
            // Imprime únicamente en formato: ID;SERVICIO;CANTIDAD
            System.out.println(i + ";" + servicio + ";" + cantidad);
        }
    }
}