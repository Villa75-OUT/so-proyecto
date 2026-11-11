import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestorInventario {
    private final Map<String, Integer> existencias = new HashMap<>();
    private int ventasConfirmadas = 0;
    private int ventasRechazadas = 0;

    public synchronized void agregar(String producto, int cantidad) {
        existencias.put(producto, cantidad);
    }

    // Consulta, validación y descuento: una sola sección crítica.
    public synchronized boolean vender(String producto, int cantidad) {
        if (cantidad <= 0) {
            ventasRechazadas++;
            return false;
        }
        Integer disponible = existencias.get(producto);
        if (disponible == null || disponible < cantidad) {
            ventasRechazadas++;
            return false;
        }
        existencias.put(producto, disponible - cantidad);
        ventasConfirmadas++;
        return true;
    }

    public synchronized int existencia(String producto) {
        return existencias.getOrDefault(producto, 0);
    }
    public synchronized int getVentasConfirmadas() { return ventasConfirmadas; }
    public synchronized int getVentasRechazadas() { return ventasRechazadas; }

    public void cargarDesde(String archivo) throws IOException {
        // Leer el archivo fuera del monitor; sincronizar solo las modificaciones.
        List<String> lineas = Files.readAllLines(Paths.get(archivo));
        synchronized (this) {
            for (String linea : lineas) {
                if (linea.trim().isEmpty()) continue;
                String[] partes = linea.split(",");
                if (partes.length >= 4) {
                    try {
                        String producto = partes[1].trim();
                        int cantidad = Integer.parseInt(partes[3].trim());
                        agregar(producto, cantidad); // monitor reentrante
                    } catch (NumberFormatException e) {
                        // Ignorar línea con cantidad inválida.
                    }
                }
            }
        }
    }
}