package filesystem.terminal;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Permite abrir varias terminales sobre el mismo disco al mismo tiempo.
 *
 * El programa principal es el unico que tiene abierto el disco. Cada terminal nueva es otra
 * ventana, TerminalRemota, que se conecta al programa principal por un puerto de la misma
 * computadora. Aqui se le crea su propia sesion en un hilo aparte. Asi todas las terminales
 * comparten el mismo sistema de archivos y la misma tabla general de archivos abiertos, y cada una
 * tiene su usuario, su carpeta actual y su propia tabla de archivos abiertos.
 */
public final class GestorTerminales {
    private static final GestorTerminales INSTANCIA = new GestorTerminales();

    private ServerSocket servidor;
    private Session principal;
    private final List<Socket> conectadas = new ArrayList<>();
    private int siguienteNumero = 2;

    private GestorTerminales() {
    }

    public static GestorTerminales get() {
        return INSTANCIA;
    }

    // Abre una ventana nueva conectada a este programa. Si no se puede abrir la ventana, muestra el
    // comando para abrirla a mano.
    public synchronized void abrirTerminal(Session origen) throws IOException {
        if (servidor == null) {
            // Solo acepta conexiones que vienen de esta misma computadora.
            servidor = new ServerSocket(0, 0, InetAddress.getLoopbackAddress());
            Thread aceptador = new Thread(this::aceptar, "Aceptar terminales");
            aceptador.setDaemon(true);
            aceptador.start();
        }
        principal = origen.isPrincipal() ? origen : principal;
        String puerto = String.valueOf(servidor.getLocalPort());
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String clases = System.getProperty("java.class.path");
        String clase = TerminalRemota.class.getName();

        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            try {
                // El comando start de Windows abre una ventana de consola nueva. El primer texto
                // que recibe es el titulo de la ventana.
                new ProcessBuilder("cmd", "/c", "start", "Sistema de archivos - terminal", java, "-cp", clases,
                        clase, puerto).start();
                Mensajes.exito("Se abrio una terminal nueva en otra ventana.");
                return;
            } catch (IOException error) {
                Mensajes.error("No se pudo abrir la ventana: " + error.getMessage());
            }
        }
        System.out.println("Para abrir otra terminal, ejecute en otra consola:");
        System.out.println("  java -cp \"" + clases + "\" " + clase + " " + puerto);
    }

    public synchronized int cantidadAbiertas() {
        return conectadas.size();
    }

    // La usa la terminal principal al salir para cortar la conexion de todas las demas terminales.
    public synchronized void cerrarTodas() {
        for (Socket socket : conectadas) {
            try {
                socket.close();
            } catch (IOException error) {
                // Si la conexion ya estaba cerrada, no hay nada mas que hacer.
            }
        }
        conectadas.clear();
        if (servidor != null) {
            try {
                servidor.close();
            } catch (IOException error) {
                // Si el servidor ya estaba cerrado, tampoco hay nada mas que hacer.
            }
            servidor = null;
        }
    }

    private void aceptar() {
        ServerSocket escucha;
        synchronized (this) {
            escucha = servidor;
        }
        while (!escucha.isClosed()) {
            try {
                Socket socket = escucha.accept();
                int numero;
                synchronized (this) {
                    conectadas.add(socket);
                    numero = siguienteNumero++;
                }
                Thread hilo = new Thread(() -> atender(socket, numero), "Terminal " + numero);
                hilo.setDaemon(true);
                hilo.start();
            } catch (IOException error) {
                return; // el servidor se cerro, asi que ya no llegan mas terminales
            }
        }
    }

    // Corre en el hilo de la terminal nueva. Pide iniciar sesion y despues lee comandos igual que
    // la terminal principal, hasta que el usuario escribe exit o cierra la ventana.
    private void atender(Socket socket, int numero) {
        try (socket; InputStream teclado = socket.getInputStream(); OutputStream pantalla = socket.getOutputStream()) {
            SalidaPorTerminal.instalar().asignarAlHiloActual(pantalla);
            Session session;
            synchronized (this) {
                session = new Session(principal, teclado);
            }
            System.out.println("Terminal " + numero + " del disco " + session.getDisk().getSuperBlock().getNombreFS());
            if (session.iniciarSesion()) {
                new Terminal(session).iniciar();
            }
        } catch (IOException error) {
            // Si la ventana se cerro o el disco ya no esta disponible, esta terminal termina.
        } finally {
            synchronized (this) {
                conectadas.remove(socket);
            }
        }
    }
}
