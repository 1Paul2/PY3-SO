package filesystem.terminal;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;

/**
 * Hace que cada terminal vea solo lo que escriben sus propios comandos.
 *
 * Todos los comandos escriben con System.out. Como cada terminal adicional corre en su propio hilo,
 * System.out se reemplaza por este objeto, que revisa que hilo esta escribiendo y manda el texto a
 * la ventana de esa terminal. Si el hilo no tiene una terminal asignada, como pasa con la terminal
 * principal, el texto va a la consola original del programa.
 */
public final class SalidaPorTerminal extends OutputStream {
    private static SalidaPorTerminal instalada;

    private final OutputStream consolaOriginal;
    private final ThreadLocal<OutputStream> destinoDelHilo = new ThreadLocal<>();

    private SalidaPorTerminal(OutputStream consolaOriginal) {
        this.consolaOriginal = consolaOriginal;
    }

    // Reemplaza System.out una sola vez, cuando se abre la primera terminal adicional.
    public static synchronized SalidaPorTerminal instalar() {
        if (instalada == null) {
            instalada = new SalidaPorTerminal(System.out);
            System.setOut(new PrintStream(instalada, true));
        }
        return instalada;
    }

    // A partir de ahora, todo lo que escriba el hilo actual se envia a este destino.
    public void asignarAlHiloActual(OutputStream destino) {
        destinoDelHilo.set(destino);
    }

    private OutputStream destino() {
        OutputStream destino = destinoDelHilo.get();
        return destino != null ? destino : consolaOriginal;
    }

    @Override
    public void write(int b) throws IOException {
        destino().write(b);
    }

    @Override
    public void write(byte[] datos, int desde, int cantidad) throws IOException {
        destino().write(datos, desde, cantidad);
    }

    @Override
    public void flush() throws IOException {
        destino().flush();
    }
}
