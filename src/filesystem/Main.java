package filesystem;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.disk.Disk;
import filesystem.terminal.Session;
import filesystem.terminal.Terminal;

public class Main {
    public static void main(String[] args) {
        if (args.length > 1) {
            Mensajes.aviso("Uso: java myFileSystem [disco.fs]");
            return;
        }

        Session session = new Session();
        try {
            if (args.length == 1) {
                session.montar(Disk.abrir(args[0]));
                Mensajes.exito("Disco abierto: " + args[0]);
                // Si se abrio un disco que ya tiene datos, primero hay que iniciar sesion con un
                // usuario y su contrasena. Si nadie logra entrar, el programa se cierra sin llegar
                // a la terminal.
                if (!session.iniciarSesion()) {
                    Mensajes.error("No se pudo iniciar sesion. Cerrando el sistema de archivos.");
                    return;
                }
            }
            System.out.println("Bienvenido al sistema de archivos.");
            new Terminal(session).iniciar();
            System.out.println("Sistema de archivos cerrado.");
        } catch (IOException error) {
            Mensajes.error("No se pudo abrir el disco: " + error.getMessage());
        } finally {
            try {
                session.cerrarDisco();
            } catch (IOException error) {
                Mensajes.error("No se pudo cerrar el disco: " + error.getMessage());
            }
        }
    }
}
