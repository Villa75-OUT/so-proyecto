import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestorInventario {

    private Map<String, Integer> existencias = new HashMap<>();
    private int ventasConfirmadas = 0;
    private int ventasRechazadas = 0;

    public synchronized void agregar(String producto, int cantidad) {
        existencias.put(producto, cantidad);
    }

    // Seccion critica completa: consulta Y descuento bajo el mismo candado.
    public synchronized boolean vender(String producto, int cantidad) {

        Integer disponible = existencias.get(producto);
        if (disponible == null) return false;

        if (disponible >= cantidad) {

            // Dejamos el sleep A PROPOSITO. Si el candado sirve,
            // el resultado tiene que ser correcto aunque la ventana sea enorme.
            try { Thread.sleep(1); } catch (InterruptedException e) { }

            existencias.put(producto, disponible - cantidad);
            ventasConfirmadas++;
            return true;
        }

        ventasRechazadas++;
        return false;
    }

    public synchronized int existencia(String producto) {
        return existencias.getOrDefault(producto, 0);
    }

    public synchronized int getVentasConfirmadas() { return ventasConfirmadas; }
    public synchronized int getVentasRechazadas() { return ventasRechazadas; }

    
//------------------------------------------------------------------------------------------------


    public void cargarDesde(String archivo) throws IOException {
       
        List<String> lineas = Files.readAllLines(Paths.get(archivo));

        
        synchronized (this) {
            for (String linea : lineas) {
                if (linea.trim().isEmpty()) continue;

                String[] partes = linea.split(",");
                if (partes.length >= 4) {
                    try {
                        String producto = partes[1].trim();
                        int cantidad = Integer.parseInt(partes[3].trim());
                        agregar(producto, cantidad);
                    } catch (NumberFormatException e) {
                       
                    }
                }
            }
        }
    }
}