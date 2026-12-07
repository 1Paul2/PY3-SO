package filesystem.structures;

import java.io.IOException;
import java.nio.ByteBuffer;
import filesystem.disk.Bitmap;
import filesystem.disk.Disk;
import filesystem.disk.SuperBlock;

/**
 * Tabla de i-nodos del disco. Lee y guarda los i-nodos en su zona del disco y usa un mapa de bits
 * para saber cuales estan libres y cuales ocupados.
 */
public final class InodeTable {
    private final Disk disk;
    private final Bitmap ocupacion;
    private final int inicio;
    private final int registrosPorBloque;

    public InodeTable(Disk disk) throws IOException {
        this.disk = disk;
        SuperBlock sb = disk.getSuperBlock();
        inicio = sb.getInicioTablaInodos();
        registrosPorBloque = sb.getTamanioBloque() / SuperBlock.TAMANIO_INODO;
        ocupacion = new Bitmap(disk, sb.getInicioBitmapInodos(), sb.getTotalInodos());
    }

    public Inode reservar(Inode.Tipo tipo, int duenio, int grupo, int permisos) throws IOException {
        int numero = ocupacion.buscarLibre(0);
        if (numero < 0) {
            throw new IOException("No quedan i-nodos libres");
        }
        Inode inodo = Inode.nuevo(numero, tipo, duenio, grupo, permisos);
        escribirRegistro(numero, inodo.serializar());
        cambiarOcupacion(numero, true);
        return inodo;
    }

    public Inode leer(int numero) throws IOException {
        exigirOcupado(numero);
        byte[] bloque = disk.readBlock(bloqueDe(numero));
        try {
            return Inode.deserializar(numero,
                    ByteBuffer.wrap(bloque, offsetDe(numero), SuperBlock.TAMANIO_INODO));
        } catch (IllegalArgumentException error) {
            throw new IOException("Registro de i-nodo invalido: " + numero, error);
        }
    }

    public void guardar(Inode inodo) throws IOException {
        exigirOcupado(inodo.numero());
        escribirRegistro(inodo.numero(), inodo.serializar());
    }

    public void liberar(int numero) throws IOException {
        exigirOcupado(numero);
        cambiarOcupacion(numero, false);
    }

    public int ocupados() {
        return ocupacion.ocupados();
    }

    private void cambiarOcupacion(int numero, boolean ocupado) throws IOException {
        ocupacion.marcar(numero, ocupado);
        try {
            ocupacion.guardar();
        } catch (IOException error) {
            ocupacion.marcar(numero, !ocupado);
            throw error;
        }
    }

    private void exigirOcupado(int numero) throws IOException {
        if (numero < 0 || numero >= disk.getSuperBlock().getTotalInodos() || !ocupacion.estaOcupado(numero)) {
            throw new IOException("I-nodo inexistente: " + numero);
        }
    }

    private void escribirRegistro(int numero, byte[] registro) throws IOException {
        int bloque = bloqueDe(numero);
        byte[] datos = disk.readBlock(bloque);
        System.arraycopy(registro, 0, datos, offsetDe(numero), registro.length);
        disk.writeBlock(bloque, datos);
    }

    private int bloqueDe(int numero) {
        return inicio + numero / registrosPorBloque;
    }

    private int offsetDe(int numero) {
        return numero % registrosPorBloque * SuperBlock.TAMANIO_INODO;
    }
}
