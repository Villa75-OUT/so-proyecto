
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ServidorPedidos {

  
    static final String RENTA = "HOTEL AUTLAN DE LA GRANA ";

    public static void main(String[] args) throws InterruptedException {

    
        long pid = ProcessHandle.current().pid();

        registrar("Servidor de " + RENTA + " listo. PID " + pid);

        // TODO: registra tambien en que directorio arranco el servidor.
            registrar("Directorio actual: " + System.getProperty("user.dir"));

        // Un servidor no termina: se queda vivo esperando trabajo.
        // Por ahora "esperar" es solo dormir y dar senales de vida.
        while (true) {
            Thread.sleep(5000);
            registrar("En espera de Registros");
        }
    }

    static void registrar(String mensaje) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        System.out.println("[" + hora + "] " + mensaje);
    }
}