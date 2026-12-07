package filesystem.disk;

import java.nio.ByteBuffer;
import java.util.Arrays;

public class SuperBlock {
    public static final int MAGIC_NUMBER = 0x50593346;

    // La estrategia de asignacion es indexada. Cada archivo tiene un i-nodo con la lista de sus
    // bloques, que son 10 punteros directos y 1 puntero indirecto.

    public static final int ESTRATEGIA_INDEXADA = 3;
    public static final String NOMBRE_ESTRATEGIA = "Indexada (i-nodos: 10 punteros directos + 1 indirecto)";

    // Se reserva un i-nodo por cada 4 bloques del disco.
    public static final int BLOQUES_POR_INODO = 4;

    // Cada i-nodo ocupa 128 bytes en la tabla de i-nodos.
    public static final int TAMANIO_INODO = 128;

    // Cantidad de bytes que ocupa el superbloque dentro del bloque 0. El detalle de cada campo esta
    // en toBytes.
    public static final int TAMANIO_BYTES = 76;

    private final String nombreFS;
    private final int totalBloques;
    private final int tamanioBloque;
    private final int totalInodos;
    private final int inicioBitmapBloques;
    private final int inicioBitmapInodos;
    private final int inicioTablaInodos;
    private final int inicioDatos;
    private final int estrategia;
    private final long fechaFormato;

    /**
     * Crea un superbloque nuevo y calcula donde empieza cada zona del disco. Cada zona empieza
     * justo donde termina la anterior.
     */
    public SuperBlock(String nombreFS, int totalBloques, int tamanioBloque) {
        this.nombreFS = nombreFS;
        this.totalBloques = totalBloques;
        this.tamanioBloque = tamanioBloque;
        this.totalInodos = totalBloques / BLOQUES_POR_INODO;
        this.estrategia = ESTRATEGIA_INDEXADA;
        this.fechaFormato = System.currentTimeMillis();

        this.inicioBitmapBloques = 1;
        this.inicioBitmapInodos = inicioBitmapBloques + bloquesBitmap(totalBloques, tamanioBloque);
        this.inicioTablaInodos = inicioBitmapInodos + bloquesBitmap(totalInodos, tamanioBloque);
        this.inicioDatos = inicioTablaInodos + bloquesTablaInodos(totalInodos, tamanioBloque);
    }

    /**
     * Constructor con todos los campos. Lo usa fromBytes para reconstruir un superbloque que ya
     * estaba guardado en el disco.
     */
    private SuperBlock(String nombreFS, int totalBloques, int tamanioBloque, int totalInodos,
            int inicioBitmapBloques, int inicioBitmapInodos, int inicioTablaInodos, int inicioDatos,
            int estrategia, long fechaFormato) {
        this.nombreFS = nombreFS;
        this.totalBloques = totalBloques;
        this.tamanioBloque = tamanioBloque;
        this.totalInodos = totalInodos;
        this.inicioBitmapBloques = inicioBitmapBloques;
        this.inicioBitmapInodos = inicioBitmapInodos;
        this.inicioTablaInodos = inicioTablaInodos;
        this.inicioDatos = inicioDatos;
        this.estrategia = estrategia;
        this.fechaFormato = fechaFormato;
    }

    // Calcula cuantos bloques ocupa un mapa de bits para cierta cantidad de elementos. Se usa un
    // bit por elemento y 8 bits por byte, y el resultado se redondea hacia arriba a bloques
    // completos.
    private static int bloquesBitmap(int cantidad, int tamanioBloque) {
        int bytes = (cantidad + 7) / 8;
        return (bytes + tamanioBloque - 1) / tamanioBloque;
    }

    // Calcula cuantos bloques ocupa la tabla de i-nodos, redondeando hacia arriba.
    private static int bloquesTablaInodos(int totalInodos, int tamanioBloque) {
        long bytes = (long) totalInodos * TAMANIO_INODO;
        return (int) ((bytes + tamanioBloque - 1) / tamanioBloque);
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

    // Tamano total del disco en bytes, que es el total de bloques por el tamano de cada bloque.
    public long getDiskSize() {
        return (long) totalBloques * tamanioBloque;
    }

    public int getTotalInodos() {
        return totalInodos;
    }

    public int getInicioBitmapBloques() {
        return inicioBitmapBloques;
    }

    public int getInicioBitmapInodos() {
        return inicioBitmapInodos;
    }

    public int getInicioTablaInodos() {
        return inicioTablaInodos;
    }

    public int getInicioDatos() {
        return inicioDatos;
    }

    public int getEstrategia() {
        return estrategia;
    }

    public long getFechaFormato() {
        return fechaFormato;
    }

    /**
     * Convierte el superbloque en 76 bytes para guardarlo en el bloque 0 del disco. Los campos se
     * escriben en el mismo orden en que despues los lee fromBytes.
     */
    public byte[] toBytes() {
        ByteBuffer buffer = ByteBuffer.allocate(TAMANIO_BYTES);

        buffer.putInt(MAGIC_NUMBER);
        buffer.put(Arrays.copyOf(nombreFS.getBytes(), 32));
        buffer.putInt(totalBloques);
        buffer.putInt(tamanioBloque);
        buffer.putInt(totalInodos);
        buffer.putInt(inicioBitmapBloques);
        buffer.putInt(inicioBitmapInodos);
        buffer.putInt(inicioTablaInodos);
        buffer.putInt(inicioDatos);
        buffer.putInt(estrategia);
        buffer.putLong(fechaFormato);

        return buffer.array();
    }

    /**
     * Reconstruye un superbloque a partir de los bytes leidos del bloque 0, leyendo los campos en
     * el mismo orden en que los escribe toBytes. Si el numero magico no coincide, significa que el
     * archivo no es un disco de este sistema de archivos y se lanza un error.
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
        int inodos = buffer.getInt();
        int bitmapBloques = buffer.getInt();
        int bitmapInodos = buffer.getInt();
        int tablaInodos = buffer.getInt();
        int datosInicio = buffer.getInt();
        int estrategia = buffer.getInt();
        long fecha = buffer.getLong();

        return new SuperBlock(nombre, total, tamanio, inodos, bitmapBloques, bitmapInodos,
                tablaInodos, datosInicio, estrategia, fecha);
    }

}
