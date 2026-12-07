package filesystem.structures;

import java.nio.ByteBuffer;
import java.util.Arrays;
import filesystem.disk.SuperBlock;

/**
 * Un i-nodo de la tabla de i-nodos. Todos ocupan el mismo tamano y guardan el tipo, el dueno, el
 * grupo, los permisos, las fechas, el tamano, la cantidad de enlaces y los punteros a los bloques
 * de datos. Un puntero con valor cero significa que no apunta a ningun bloque.
 */
public record Inode(int numero, Tipo tipo, int duenio, int grupo, int permisos,
        long creado, long modificado, int tamanio, int enlaces, int[] directos, int indirecto) {
    public static final int PUNTEROS_DIRECTOS = 10;

    public enum Tipo {
        ARCHIVO, DIRECTORIO
    }

    public Inode {
        if (directos.length != PUNTEROS_DIRECTOS) {
            throw new IllegalArgumentException("Cantidad de punteros directos incorrecta");
        }
        directos = directos.clone();
    }

    @Override
    public int[] directos() {
        return directos.clone();
    }

    public static Inode nuevo(int numero, Tipo tipo, int duenio, int grupo, int permisos) {
        long ahora = System.currentTimeMillis();
        return new Inode(numero, tipo, duenio, grupo, permisos, ahora, ahora, 0, 1,
                new int[PUNTEROS_DIRECTOS], 0);
    }

    public Inode conContenido(int tamanio, int[] bloques, int bloqueIndirecto) {
        return new Inode(numero, tipo, duenio, grupo, permisos, creado, System.currentTimeMillis(),
                tamanio, enlaces, Arrays.copyOf(bloques, PUNTEROS_DIRECTOS), bloqueIndirecto);
    }

    // Devuelve una copia del i-nodo con otro dueno, grupo y permisos, y la usan chown, chgrp y
    // chmod. El contenido y las fechas no cambian, porque cambiar quien puede usar el archivo no
    // modifica el archivo.
    public Inode conAtributos(int nuevoDuenio, int nuevoGrupo, int nuevosPermisos) {
        return new Inode(numero, tipo, nuevoDuenio, nuevoGrupo, nuevosPermisos, creado, modificado,
                tamanio, enlaces, directos, indirecto);
    }

    public Inode conEnlaces(int nuevosEnlaces) {
        return new Inode(numero, tipo, duenio, grupo, permisos, creado, modificado,
                tamanio, nuevosEnlaces, directos, indirecto);
    }

    byte[] serializar() {
        ByteBuffer buffer = ByteBuffer.allocate(SuperBlock.TAMANIO_INODO);
        buffer.putInt(tipo == Tipo.ARCHIVO ? 1 : 2);
        buffer.putInt(duenio).putInt(grupo).putInt(permisos);
        buffer.putLong(creado).putLong(modificado);
        buffer.putInt(tamanio).putInt(enlaces);
        for (int bloque : directos) {
            buffer.putInt(bloque);
        }
        buffer.putInt(indirecto);
        return buffer.array();
    }

    static Inode deserializar(int numero, ByteBuffer buffer) {
        Tipo tipo = switch (buffer.getInt()) {
            case 1 -> Tipo.ARCHIVO;
            case 2 -> Tipo.DIRECTORIO;
            default -> throw new IllegalArgumentException("Tipo de i-nodo invalido: " + numero);
        };
        int duenio = buffer.getInt();
        int grupo = buffer.getInt();
        int permisos = buffer.getInt();
        long creado = buffer.getLong();
        long modificado = buffer.getLong();
        int tamanio = buffer.getInt();
        int enlaces = buffer.getInt();
        int[] directos = new int[PUNTEROS_DIRECTOS];
        for (int indice = 0; indice < directos.length; indice++) {
            directos[indice] = buffer.getInt();
        }
        return new Inode(numero, tipo, duenio, grupo, permisos, creado, modificado,
                tamanio, enlaces, directos, buffer.getInt());
    }
}
