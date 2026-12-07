package filesystem.structures;

import java.util.HashMap;
import java.util.Map;

/**
 * Tabla general de archivos abiertos del sistema. Cuenta cuantas veces esta abierto cada archivo
 * segun su i-nodo, asi que si el mismo archivo se abre con dos nombres distintos, por ejemplo a
 * traves de un enlace, se cuenta como el mismo archivo.
 */
public final class OpenFileTable {
    private final Map<Integer, Integer> aperturas = new HashMap<>();

    public synchronized Apertura abrir(int inodo) {
        aperturas.merge(inodo, 1, Integer::sum);
        return new Apertura(inodo);
    }

    public synchronized int cantidadArchivos() {
        return aperturas.size();
    }

    public synchronized boolean estaAbierto(int inodo) {
        return aperturas.containsKey(inodo);
    }

    // Devuelve cuantas veces esta abierto el i-nodo en este momento, o 0 si esta cerrado. Lo
    // muestra viewFCB.
    public synchronized int aperturas(int inodo) {
        return aperturas.getOrDefault(inodo, 0);
    }

    public final class Apertura implements AutoCloseable {
        private final int inodo;
        private boolean cerrada;

        private Apertura(int inodo) {
            this.inodo = inodo;
        }

        @Override
        public void close() {
            synchronized (OpenFileTable.this) {
                if (cerrada) {
                    return;
                }
                aperturas.computeIfPresent(inodo, (numero, cantidad) -> cantidad == 1 ? null : cantidad - 1);
                cerrada = true;
            }
        }
    }
}
