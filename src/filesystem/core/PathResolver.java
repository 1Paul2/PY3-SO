package filesystem.core;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;

/** Recorre las entradas de directorio del disco para resolver una ruta. */
public final class PathResolver {
    public static final Ubicacion RAIZ = new Ubicacion(FileSystem.INODO_RAIZ, "", null);

    private PathResolver() {
    }

    public record Ubicacion(int inodo, String nombre, Ubicacion padre) {
        public String rutaAbsoluta() {
            Deque<String> nombres = new ArrayDeque<>();
            for (Ubicacion actual = this; actual.padre != null; actual = actual.padre) {
                nombres.addFirst(actual.nombre);
            }
            return "/" + String.join("/", nombres);
        }
    }

    public static Ubicacion resolver(FileSystem fs, Ubicacion base, String ruta) throws IOException {
        if (ruta.isEmpty()) {
            throw new IOException("La ruta esta vacia");
        }

        Ubicacion actual = ruta.startsWith("/") ? RAIZ : base;
        for (String nombre : ruta.split("/")) {
            if (nombre.isEmpty()) {
                continue;
            }
            exigirDirectorio(fs, actual);
            switch (nombre) {
                case "." -> { }
                case ".." -> {
                    if (actual.padre() != null) {
                        actual = actual.padre();
                    }
                }
                default -> {
                    DirectoryEntry entrada = fs.leerDirectorio(actual.inodo()).buscar(nombre);
                    if (entrada == null) {
                        throw new IOException("No existe la ruta: " + ruta);
                    }
                    actual = new Ubicacion(entrada.inodo(), entrada.nombre(), actual);
                }
            }
        }
        if (ruta.endsWith("/")) {
            exigirDirectorio(fs, actual);
        }
        return actual;
    }

    public static void exigirDirectorio(FileSystem fs, Ubicacion ubicacion) throws IOException {
        if (fs.consultar(ubicacion.inodo()).tipo() != Inode.Tipo.DIRECTORIO) {
            throw new IOException("No es un directorio: " + ubicacion.rutaAbsoluta());
        }
    }
}
