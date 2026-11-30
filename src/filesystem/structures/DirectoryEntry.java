package filesystem.structures;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** Entrada fija de 64 bytes: i-nodo y nombre UTF-8 terminado en cero. */
public record DirectoryEntry(String nombre, int inodo) {
    public static final int TAMANIO = 64;
    private static final int BYTES_NOMBRE = TAMANIO - Integer.BYTES;

    public DirectoryEntry {
        int longitud = nombre.getBytes(StandardCharsets.UTF_8).length;
        if (inodo < 0 || longitud == 0 || longitud >= BYTES_NOMBRE || nombre.indexOf(0) >= 0
                || nombre.contains("/") || nombre.equals(".") || nombre.equals("..")) {
            throw new IllegalArgumentException("Entrada de directorio invalida: " + nombre);
        }
    }

    void escribir(ByteBuffer buffer) {
        buffer.putInt(inodo);
        byte[] bytesNombre = nombre.getBytes(StandardCharsets.UTF_8);
        buffer.put(bytesNombre);
        buffer.position(buffer.position() + BYTES_NOMBRE - bytesNombre.length);
    }

    static DirectoryEntry leer(ByteBuffer buffer) {
        int inodo = buffer.getInt();
        byte[] nombre = new byte[BYTES_NOMBRE];
        buffer.get(nombre);
        int longitud = 0;
        while (longitud < nombre.length && nombre[longitud] != 0) {
            longitud++;
        }
        return new DirectoryEntry(new String(nombre, 0, longitud, StandardCharsets.UTF_8), inodo);
    }
}
