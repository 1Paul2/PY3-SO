package filesystem;

import java.io.IOException;
import filesystem.disk.Disk;
import filesystem.terminal.Session;
import filesystem.terminal.Terminal;

public class Main {
    public static void main(String[] args) {
        if (args.length > 1) {
            System.err.println("Uso: java filesystem.Main [disco.fs]");
            return;
        }

        Session session = new Session();
        try {
            if (args.length == 1) {
                session.montar(Disk.abrir(args[0]));
                System.out.println("Disco abierto: " + args[0]);
            }
            System.out.println("Bienvenido al sistema de archivos.");
            new Terminal(session).iniciar();
            System.out.println("Sistema de archivos cerrado.");
        } catch (IOException error) {
            System.err.println("No se pudo abrir el disco: " + error.getMessage());
        } finally {
            try {
                session.cerrarDisco();
            } catch (IOException error) {
                System.err.println("No se pudo cerrar el disco: " + error.getMessage());
            }
        }
    }
}
