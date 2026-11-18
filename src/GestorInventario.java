import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class GestorInventario {
    // ConcurrentHashMap evita errores si dos productos distintos se modifican a la vez
    private final Map<String, Integer> existencias = new ConcurrentHashMap<>();
    private final Map<String, Object> candados = new ConcurrentHashMap<>();
    
    private final AtomicInteger ventasConfirmadas = new AtomicInteger(0);
    private final AtomicInteger ventasRechazadas = new AtomicInteger(0);

    // Crea un candado único para el producto si aún no existe
    private Object obtenerCandado(String producto) {
        return candados.computeIfAbsent(producto, k -> new Object());
    }

    public void agregar(String producto, int cantidad) {
        synchronized (obtenerCandado(producto)) {
            existencias.put(producto, cantidad);
        }
    }

    public boolean vender(String producto, int cantidad) {
        if (cantidad <= 0) {
            ventasRechazadas.incrementAndGet();
            return false;
        }
        synchronized (obtenerCandado(producto)) {
            Integer disponible = existencias.get(producto);
            if (disponible == null || disponible < cantidad) {
                ventasRechazadas.incrementAndGet();
                return false;
            }
            existencias.put(producto, disponible - cantidad);
            ventasConfirmadas.incrementAndGet();
            return true;
        }
    }

    // --- AQUÍ SE INTEGRA EL MÉTODO TRANSFERIR SIN DEADLOCK ---
    public boolean transferir(String desde, String hacia, int cantidad) {
        if (cantidad <= 0 || desde.equals(hacia)) return false;

        // Ordenar alfabéticamente garantiza que todos los hilos pidan los candados en el mismo orden
        String primero = desde.compareTo(hacia) < 0 ? desde : hacia;
        String segundo = desde.compareTo(hacia) < 0 ? hacia : desde;

        synchronized (obtenerCandado(primero)) {
            synchronized (obtenerCandado(segundo)) {
                Integer dispDesde = existencias.get(desde);
                if (dispDesde == null || dispDesde < cantidad) {
                    return false; // No hay suficiente stock para transferir
                }
                existencias.put(desde, dispDesde - cantidad);
                existencias.put(hacia, existencias.getOrDefault(hacia, 0) + cantidad);
                return true;
            }
        }
    }

    public int existencia(String producto) {
        synchronized (obtenerCandado(producto)) {
            return existencias.getOrDefault(producto, 0);
        }
    }

    public int getVentasConfirmadas() { return ventasConfirmadas.get(); }
    public int getVentasRechazadas() { return ventasRechazadas.get(); }

    public void cargarDesde(String archivo) throws IOException {
        List<String> lineas = Files.readAllLines(Paths.get(archivo));
        for (String linea : lineas) {
            if (linea.trim().isEmpty()) continue;
            String[] partes = linea.split(",");
            if (partes.length >= 4) {
                try {
                    String producto = partes[1].trim();
                    int cantidad = Integer.parseInt(partes[3].trim());
                    agregar(producto, cantidad); // Usa el candado individual del producto
                } catch (NumberFormatException e) {
                    // Ignorar línea con cantidad inválida
                }
            }
        }
    }
}