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
    public synchronized byte[] readBlock(int n) throws IOException {
        validarBloque(n);
        byte[] datos = new byte[superBlock.getTamanioBloque()];
        // Mueve el puntero del archivo al inicio del bloque n y lee los datos en el
        // arreglo.
        diskFile.seek((long) n * superBlock.getTamanioBloque());
        // Lee los datos del bloque en el arreglo de bytes.
        diskFile.readFully(datos);
        return datos;
    }

    public synchronized void writeBlock(int n, byte[] datos) throws IOException {
        validarBloque(n);
        if (datos.length > superBlock.getTamanioBloque()) {
            throw new IOException("Los datos exceden el tamano de un bloque");
        }
        /*
         * Mueve el puntero del archivo al inicio del bloque n y escribe los
         * datos del arreglo en el bloque.
         */
        diskFile.seek((long) n * superBlock.getTamanioBloque());
        diskFile.write(Arrays.copyOf(datos, superBlock.getTamanioBloque()));
    }

    private void validarBloque(int n) throws IOException {
        if (n < 0 || n >= superBlock.getTotalBloques()) {
            throw new IOException("Bloque fuera del disco: " + n);
        }
    }

    public synchronized void close() throws IOException {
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
        try {
            disk.diskFile.setLength(0);
            disk.diskFile.setLength(superBlock.getDiskSize());
            disk.writeBlock(0, superBlock.toBytes());

            Bitmap bloques = new Bitmap(disk, superBlock.getInicioBitmapBloques(), superBlock.getTotalBloques());
            for (int bloque = 0; bloque < superBlock.getInicioDatos(); bloque++) {
                bloques.marcar(bloque, true);
            }
            bloques.guardar();
        } catch (IOException | RuntimeException error) {
            try {
                disk.close();
            } catch (IOException cierre) {
                error.addSuppressed(cierre);
            }
            throw error;
        }

        return disk;
    }
}
