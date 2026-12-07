package filesystem.core;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;

/**
 * Convierte una ruta escrita por el usuario, como /user/ana/docs, en el i-nodo al que apunta. Para
 * eso recorre las carpetas del disco una por una, desde la raiz o desde la carpeta actual.
 */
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

    public record Destino(Ubicacion padre, String nombre) {
    }

    public static Destino resolverDestino(FileSystem fs, Ubicacion base, String ruta) throws IOException {
        return resolverDestino(fs, base, ruta, null);
    }

    public static Destino resolverDestino(FileSystem fs, Ubicacion base, String ruta, Session session)
            throws IOException {
        int fin = ruta.length();
        while (fin > 0 && ruta.charAt(fin - 1) == '/') {
            fin--;
        }
        if (fin == 0) {
            throw new IOException("Falta el nombre de la entrada");
        }
        int separador = ruta.lastIndexOf('/', fin - 1);
        Ubicacion padre = separador < 0 ? base : resolver(fs, base, ruta.substring(0, separador + 1), session);
        return new Destino(padre, ruta.substring(separador + 1, fin));
    }

    public static Ubicacion resolver(FileSystem fs, Ubicacion base, String ruta) throws IOException {
        return resolver(fs, base, ruta, null);
    }

    public static Ubicacion resolver(FileSystem fs, Ubicacion base, String ruta, Session session)
            throws IOException {
        if (ruta.isEmpty()) {
            throw new IOException("La ruta esta vacia");
        }

        Ubicacion actual = ruta.startsWith("/") ? RAIZ : base;
        for (String nombre : ruta.split("/")) {
            if (nombre.isEmpty()) {
                continue;
            }
            exigirDirectorio(fs, actual);
            if (session != null) {
                Permisos.exigir(session, fs.consultar(actual.inodo()), Permisos.EJECUTAR);
            }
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
            if (session != null) {
                Permisos.exigir(session, fs.consultar(actual.inodo()), Permisos.EJECUTAR);
            }
        }
        return actual;
    }

    public static void exigirDirectorio(FileSystem fs, Ubicacion ubicacion) throws IOException {
        if (fs.consultar(ubicacion.inodo()).tipo() != Inode.Tipo.DIRECTORIO) {
            throw new IOException("No es un directorio: " + ubicacion.rutaAbsoluta());
        }
    }
}
