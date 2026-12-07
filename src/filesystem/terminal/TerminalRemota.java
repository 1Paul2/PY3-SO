package filesystem.terminal;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;

/**
 * Programa que corre en cada ventana de terminal adicional. No abre el disco, solo se conecta al
 * programa principal a traves de GestorTerminales, le envia lo que el usuario escribe y muestra lo
 * que el programa le responde. Se ejecuta con java filesystem.terminal.TerminalRemota seguido del
 * numero de puerto.
 */
public final class TerminalRemota {
    private TerminalRemota() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            Mensajes.aviso("Uso: java filesystem.terminal.TerminalRemota <puerto>");
            return;
        }
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), Integer.parseInt(args[0]))) {
            // Un hilo muestra en pantalla lo que llega del programa principal.
            Thread pantalla = new Thread(() -> copiar(socket, true));
            pantalla.start();
            // Este otro hilo envia lo que el usuario escribe en el teclado.
            copiar(socket, false);
            pantalla.join();
        } catch (IOException | NumberFormatException error) {
            Mensajes.error("No se pudo conectar con el sistema de archivos: " + error.getMessage());
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
        System.out.println("Terminal cerrada.");
        // Al terminar, el hilo del teclado puede quedarse esperando una tecla, asi que se cierra
        // todo el programa.
        System.exit(0);
    }

    private static void copiar(Socket socket, boolean haciaPantalla) {
        try {
            InputStream desde = haciaPantalla ? socket.getInputStream() : System.in;
            OutputStream hacia = haciaPantalla ? System.out : socket.getOutputStream();
            byte[] buffer = new byte[1024];
            int leidos;
            while ((leidos = desde.read(buffer)) != -1) {
                hacia.write(buffer, 0, leidos);
                hacia.flush();
            }
            if (haciaPantalla) {
                // El programa principal cerro la conexion, por ejemplo con exit, asi que ya no hace
                // falta seguir leyendo el teclado.
                System.out.println();
                System.out.println("Terminal cerrada.");
                System.exit(0);
            }
            socket.shutdownOutput();
        } catch (IOException error) {
            if (haciaPantalla) {
                System.out.println("Terminal cerrada.");
                System.exit(0);
            }
        }
    }
}
