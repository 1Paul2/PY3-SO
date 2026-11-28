package filesystem.disk;

import java.io.RandomAccessFile;
import java.io.IOException;
import java.util.Arrays;

/**
 * Disco virtual (archivo .fs). Lee y escribe bloques completos con
 * RandomAccessFile.
 */
public class Disk {
    private final RandomAccessFile diskFile;
    private final SuperBlock superBlock;

    public Disk(String ruta, SuperBlock superBlock) throws IOException {
        this.diskFile = new RandomAccessFile(ruta, "rw");
        this.superBlock = superBlock;

    }

    // Recibe un bloque n y devuelve un arreglo de bytes con los datos del bloque.
    public byte[] readBlock(int n) throws IOException {
        byte[] datos = new byte[superBlock.getTamanioBloque()];
        // Mueve el puntero del archivo al inicio del bloque n y lee los datos en el
        // arreglo.
        diskFile.seek((long) n * superBlock.getTamanioBloque());
        // Lee los datos del bloque en el arreglo de bytes.
        diskFile.readFully(datos);
        return datos;
    }

    public void writeBlock(int n, byte[] datos) throws IOException {
        /*
         * Mueve el puntero del archivo al inicio del bloque n y escribe los
         * datos del arreglo en el bloque.
         */
        diskFile.seek((long) n * superBlock.getTamanioBloque());
        diskFile.write(Arrays.copyOf(datos, superBlock.getTamanioBloque()));
    }

    public void close() throws IOException {
        diskFile.close();
    }

    public SuperBlock getSuperBlock() {
        return superBlock;
    }

    /**
     * Crea un disco nuevo borra lo que hubiera en el archivo,
     * lo llena de ceros hasta el tamano total y guarda el superbloque en el
     * bloque 0. Se escribe en trozos de 64 KB para que sea rapido.
     */
    public static Disk crear(String ruta, SuperBlock superBlock) throws IOException {
        Disk disk = new Disk(ruta, superBlock);
        disk.diskFile.setLength(0);

        byte[] ceros = new byte[64 * 1024];
        long restante = superBlock.getDiskSize();
        while (restante > 0) {
            int cantidad = (int) Math.min(ceros.length, restante);
            disk.diskFile.write(ceros, 0, cantidad);
            restante -= cantidad;
        }

        disk.writeBlock(0, superBlock.toBytes());
        return disk;
    }
}
