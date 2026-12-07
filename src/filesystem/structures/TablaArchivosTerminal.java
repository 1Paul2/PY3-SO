package filesystem.structures;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabla de archivos abiertos de una terminal. Es el primer nivel de una tabla de dos niveles. Cada
 * proceso, que en este sistema es cada terminal, tiene su propia lista de lo que abrio, y cada
 * entrada apunta a la tabla general del sistema, OpenFileTable, que cuenta cuantas veces esta
 * abierto cada archivo sumando todas las terminales.
 */
public final class TablaArchivosTerminal {
    // Una fila de la tabla. Guarda el descriptor que identifica la apertura, el archivo y desde
    // cuando esta abierto.
    public record Entrada(int descriptor, int inodo, String ruta, long abierto) {
    }

    private final List<Entrada> entradas = new ArrayList<>();
    private int siguienteDescriptor;

    // Registra la apertura en esta terminal. Antes ya se tuvo que registrar en la tabla general del
    // sistema, y al cerrar el archivo se quita de las dos.
    public synchronized Abierto abrir(OpenFileTable.Apertura general, int inodo, String ruta) {
        Entrada entrada = new Entrada(siguienteDescriptor++, inodo, ruta, System.currentTimeMillis());
        entradas.add(entrada);
        return new Abierto(entrada, general);
    }

    public synchronized List<Entrada> entradas() {
        return List.copyOf(entradas);
    }

    public final class Abierto implements AutoCloseable {
        private final Entrada entrada;
        private final OpenFileTable.Apertura general;

        private Abierto(Entrada entrada, OpenFileTable.Apertura general) {
            this.entrada = entrada;
            this.general = general;
        }

        @Override
        public void close() {
            synchronized (TablaArchivosTerminal.this) {
                entradas.remove(entrada);
            }
            general.close();
        }
    }
}
