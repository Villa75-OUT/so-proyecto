public class Zombi {
    public static void main(String[] args) throws Exception {

        ProcessBuilder pb = new ProcessBuilder("sleep", "1");
        Process hijo = pb.start();

        System.out.println("Hijo lanzado con PID " + hijo.pid());

        // Espera a que el proceso termine y recoge su estado de salida
        int exitCode = hijo.waitFor();
        System.out.println("Hijo finalizado con código: " + exitCode);
            
        // El padre puede seguir trabajando sin dejar zombis en el SO
        Thread.sleep(60000);
    }
}