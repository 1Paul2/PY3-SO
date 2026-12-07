package filesystem.disk;

import java.io.IOException;
import java.util.Arrays;
import java.util.BitSet;

/**
 * Mapa de bits que se guarda en el disco y marca que elementos estan libres y cuales estan
 * ocupados. Cada bit representa un bloque o un i-nodo: un 1 significa ocupado y un 0 significa
 * libre.
 */
public final class Bitmap {
    private final Disk disk;
    private final int inicio;
    private final int cantidad;
    private final BitSet bits;

    public Bitmap(Disk disk, int inicio, int cantidad) throws IOException {
        this.disk = disk;
        this.inicio = inicio;
        this.cantidad = cantidad;
        int tamanioBloque = disk.getSuperBlock().getTamanioBloque();
        byte[] datos = new byte[(cantidad + 7) / 8];
        for (int offset = 0; offset < datos.length; offset += tamanioBloque) {
            byte[] bloque = disk.readBlock(inicio + offset / tamanioBloque);
            System.arraycopy(bloque, 0, datos, offset, Math.min(tamanioBloque, datos.length - offset));
        }
        bits = BitSet.valueOf(datos);
        bits.clear(cantidad, Math.max(cantidad, bits.length()));
    }

    public int buscarLibre(int desde) {
        int libre = bits.nextClearBit(desde);
        return libre < cantidad ? libre : -1;
    }

    public int ocupados() {
        return bits.cardinality();
    }

    public boolean estaOcupado(int indice) {
        validar(indice);
        return bits.get(indice);
    }

    public void marcar(int indice, boolean ocupado) {
        validar(indice);
        bits.set(indice, ocupado);
    }

    public void guardar() throws IOException {
        int tamanioBloque = disk.getSuperBlock().getTamanioBloque();
        byte[] datos = Arrays.copyOf(bits.toByteArray(), (cantidad + 7) / 8);
        for (int offset = 0; offset < datos.length; offset += tamanioBloque) {
            int fin = Math.min(offset + tamanioBloque, datos.length);
            disk.writeBlock(inicio + offset / tamanioBloque, Arrays.copyOfRange(datos, offset, fin));
        }
    }

    private void validar(int indice) {
        if (indice < 0 || indice >= cantidad) {
            throw new IndexOutOfBoundsException("Indice fuera del bitmap: " + indice);
        }
    }
}
