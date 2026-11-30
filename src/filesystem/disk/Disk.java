package filesystem.disk;

import java.io.RandomAccessFile;
import java.io.IOException;
import java.util.Arrays;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Disco virtual (archivo .fs). Lee y escribe bloques completos con
 * RandomAccessFile.
 */
public class Disk implements AutoCloseable {
    private final RandomAccessFile diskFile;
    private final SuperBlock superBlock;

    private Disk(RandomAccessFile diskFile, SuperBlock superBlock) {
        this.diskFile = diskFile;
        this.superBlock = superBlock;
    }

    public static Disk abrir(String ruta) throws IOException {
        if (!Files.isRegularFile(Path.of(ruta))) {
            throw new IOException("No existe el disco: " + ruta);
        }
        RandomAccessFile archivo = abrirConBloqueo(ruta);
        try {
            byte[] cabecera = new byte[SuperBlock.TAMANIO_BYTES];
            archivo.readFully(cabecera);
            SuperBlock sb = SuperBlock.fromBytes(cabecera);
            validarSuperbloque(sb, archivo.length());
            return new Disk(archivo, sb);
        } catch (IOException | IllegalArgumentException error) {
            cerrarTrasError(archivo, error);
            throw new IOException("Disco invalido: " + ruta, error);
        }
    }

    private static RandomAccessFile abrirConBloqueo(String ruta) throws IOException {
        RandomAccessFile archivo = new RandomAccessFile(ruta, "rw");
        try {
            if (archivo.getChannel().tryLock() == null) {
                throw new IOException("El disco ya esta abierto: " + ruta);
            }
            return archivo;
        } catch (OverlappingFileLockException error) {
            cerrarTrasError(archivo, error);
            throw new IOException("El disco ya esta abierto: " + ruta, error);
        } catch (IOException error) {
            cerrarTrasError(archivo, error);
            throw error;
        }
    }

    private static void cerrarTrasError(RandomAccessFile archivo, Exception error) {
        try {
            archivo.close();
        } catch (IOException cierre) {
            error.addSuppressed(cierre);
        }
    }

    private static void validarSuperbloque(SuperBlock sb, long longitud) throws IOException {
        int tamanio = sb.getTamanioBloque();
        if ((tamanio != 512 && tamanio != 1024 && tamanio != 2048 && tamanio != 4096)
                || sb.getTotalBloques() <= 0 || sb.getDiskSize() != longitud
                || sb.getTotalBloques() > 512L * 1024 * 1024 / tamanio) {
            throw new IOException("Geometria de disco invalida");
        }
        SuperBlock esperado = new SuperBlock(sb.getNombreFS(), sb.getTotalBloques(), tamanio);
        if (sb.getTotalInodos() != esperado.getTotalInodos() || sb.getTotalInodos() == 0
                || sb.getInicioBitmapBloques() != esperado.getInicioBitmapBloques()
                || sb.getInicioBitmapInodos() != esperado.getInicioBitmapInodos()
                || sb.getInicioTablaInodos() != esperado.getInicioTablaInodos()
                || sb.getInicioDatos() != esperado.getInicioDatos()
                || sb.getInicioDatos() >= sb.getTotalBloques() || sb.getEstrategia() != esperado.getEstrategia()) {
            throw new IOException("Distribucion de metadatos invalida");
        }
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

    @Override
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
        validarSuperbloque(superBlock, superBlock.getDiskSize());
        Disk disk = new Disk(abrirConBloqueo(ruta), superBlock);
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
