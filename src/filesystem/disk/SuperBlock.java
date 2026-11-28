package filesystem.disk;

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

}
