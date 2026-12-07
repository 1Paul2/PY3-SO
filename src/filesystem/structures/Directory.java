package filesystem.structures;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Contenido de una carpeta. Es la lista de entradas, cada una con un nombre y un numero de i-nodo,
 * que se guarda en los bloques de datos del i-nodo de la carpeta.
 */
public final class Directory {
    private final Map<String, DirectoryEntry> entradas = new LinkedHashMap<>();

    public void agregar(DirectoryEntry entrada) {
        if (entradas.putIfAbsent(entrada.nombre(), entrada) != null) {
            throw new IllegalArgumentException("Ya existe una entrada con nombre " + entrada.nombre());
        }
    }

    public DirectoryEntry buscar(String nombre) {
        return entradas.get(nombre);
    }

    public DirectoryEntry eliminar(String nombre) {
        return entradas.remove(nombre);
    }

    public List<DirectoryEntry> listar() {
        return List.copyOf(entradas.values());
    }

    public byte[] serializar() {
        ByteBuffer buffer = ByteBuffer.allocate(entradas.size() * DirectoryEntry.TAMANIO);
        for (DirectoryEntry entrada : entradas.values()) {
            entrada.escribir(buffer);
        }
        return buffer.array();
    }

    public static Directory deserializar(byte[] contenido) throws IOException {
        if (contenido.length % DirectoryEntry.TAMANIO != 0) {
            throw new IOException("Tamano de directorio invalido");
        }
        Directory directorio = new Directory();
        ByteBuffer buffer = ByteBuffer.wrap(contenido);
        try {
            while (buffer.hasRemaining()) {
                directorio.agregar(DirectoryEntry.leer(buffer));
            }
        } catch (IllegalArgumentException error) {
            throw new IOException("Entrada de directorio invalida", error);
        }
        return directorio;
    }
}
