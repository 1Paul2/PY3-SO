package filesystem.disk;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * MBR / superbloque (bloque 0): nombre del FS, tamano total, tamano de bloque y
 * donde empieza cada zona del disco.
 */
public class SuperBlock {
    public static final int MAGIC_NUMBER = 0x50593346;
    private final String nombreFS;
    private final int totalBloques;
    private final int tamanioBloque;

    public SuperBlock(String nombreFS, int totalBloques, int tamanioBloque) {
        this.nombreFS = nombreFS;
        this.totalBloques = totalBloques;
        this.tamanioBloque = tamanioBloque;
    }

    public String getNombreFS() {
        return nombreFS;
    }

    public int getTotalBloques() {
        return totalBloques;
    }

    public int getTamanioBloque() {
        return tamanioBloque;
    }

    public long getDiskSize() {
        return (long) totalBloques * tamanioBloque;
    }

    /**
     * Convierte el superbloque en 44 bytes para guardarlo en el bloque 0 del disco.
     */
    public byte[] toBytes() {
        ByteBuffer buffer = ByteBuffer.allocate(44);

        buffer.putInt(MAGIC_NUMBER);
        buffer.put(Arrays.copyOf(nombreFS.getBytes(), 32));
        buffer.putInt(totalBloques);
        buffer.putInt(tamanioBloque);

        return buffer.array();
    }

    /**
     * Reconstruye un superbloque a partir de los bytes leidos del bloque 0.
     * Lee los campos en el mismo orden en que los escribe toBytes().
     * Lanza IllegalArgumentException si el magic number no coincide, es decir,
     * si el archivo no es un disco de este sistema de archivos.
     */
    public static SuperBlock fromBytes(byte[] datos) {
        ByteBuffer buffer = ByteBuffer.wrap(datos);

        int magic = buffer.getInt();
        if (magic != MAGIC_NUMBER) {
            throw new IllegalArgumentException("El archivo no es un disco valido de este sistema de archivos");
        }

        byte[] nombreBytes = new byte[32];
        buffer.get(nombreBytes);
        String nombre = new String(nombreBytes).trim();

        int total = buffer.getInt();
        int tamanio = buffer.getInt();

        return new SuperBlock(nombre, total, tamanio);
    }

}
