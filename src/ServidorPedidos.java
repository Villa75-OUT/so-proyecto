
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ServidorPedidos {

    static final String RENTA = "HOTEL AUTLAN DE LA GRANA ";

    public static void main(String[] args) throws IOException, InterruptedException {

        long pid = ProcessHandle.current().pid();

        registrar("Servidor de " + RENTA + " listo. PID " + pid);

        // TODO: registra tambien en que directorio arranco el servidor.
        registrar("Directorio actual: " + System.getProperty("user.dir"));

        // El servidor crea un proceso hijo y lo observa.
        ProcessBuilder pb = new ProcessBuilder("java", "GeneradorPedidos", "5");
        pb.inheritIO();                       // el hijo escribe en la misma terminal

        Process hijo = pb.start();            // aqui nace el proceso hijo

        registrar("Lance un hijo con PID " + hijo.pid());
        registrar("Yo soy el PID " + pid + ", asi que soy su padre");

        int salida = hijo.waitFor();          // el padre espera a que el hijo termine
        registrar("El hijo termino con codigo " + salida);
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
