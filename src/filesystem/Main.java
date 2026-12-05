package filesystem;

import java.io.IOException;
import java.util.Arrays;
import java.util.Scanner;
import filesystem.disk.Disk;
import filesystem.terminal.Session;
import filesystem.terminal.Terminal;

public class Main {
    // Cantidad de oportunidades para escribir bien el usuario y la contrasena.
    private static final int INTENTOS_LOGIN = 3;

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
                // Un disco con datos solo se puede usar despues de identificarse:
                // si nadie inicia sesion, se cierra sin entrar a la terminal.
                if (!iniciarSesion(session)) {
                    System.out.println("No se pudo iniciar sesion. Cerrando el sistema de archivos.");
                    return;
                }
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

    // Pide usuario y contrasena hasta INTENTOS_LOGIN veces.
    // Devuelve true si alguien inicio sesion; en ese caso la sesion queda en su HOME.
    // Devuelve false si se acabaron los intentos o si ya no hay mas entrada (Ctrl+D / Ctrl+Z).
    private static boolean iniciarSesion(Session session) throws IOException {
        Scanner entrada = session.getEntrada();
        for (int intento = 1; intento <= INTENTOS_LOGIN; intento++) {
            System.out.print("Usuario: ");
            if (!entrada.hasNextLine()) {
                return false;
            }
            String nombre = entrada.nextLine().trim();

            char[] contrasena = session.leerContrasena("Contrasena: ");
            if (contrasena == null) {
                return false;
            }
            try {
                // cambiarUsuario revisa la contrasena contra el hash guardado en el disco.
                if (session.cambiarUsuario(nombre, contrasena)) {
                    return true;
                }
            } finally {
                // Borra la contrasena de la memoria apenas se termina de usar.
                Arrays.fill(contrasena, '\0');
            }
            System.out.println("Usuario o contrasena incorrectos. Intentos restantes: " + (INTENTOS_LOGIN - intento));
        }
        return false;
    }
}
