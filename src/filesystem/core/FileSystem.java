package filesystem.core;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import filesystem.disk.Bitmap;
import filesystem.disk.Disk;
import filesystem.disk.SuperBlock;
import filesystem.structures.Directory;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;
import filesystem.structures.InodeTable;
import filesystem.structures.OpenFileTable;

/**
 * Es el centro del sistema de archivos. A partir del numero de i-nodo permite leer y escribir el
 * contenido de archivos y carpetas, y lleva el control de los bloques libres y ocupados del disco.
 */
public final class FileSystem {
    public static final int INODO_RAIZ = 0;

    private final Disk disk;
    private final OpenFileTable archivosAbiertos = new OpenFileTable();
    private final InodeTable inodos;
    private final Bitmap bloques;
    private final int tamanioBloque;
    private final int inicioDatos;

    public FileSystem(Disk disk) throws IOException {
        this.disk = disk;
        SuperBlock sb = disk.getSuperBlock();
        tamanioBloque = sb.getTamanioBloque();
        inicioDatos = sb.getInicioDatos();
        bloques = new Bitmap(disk, sb.getInicioBitmapBloques(), sb.getTotalBloques());
        inodos = new InodeTable(disk);
    }

    public synchronized void inicializarRaiz() throws IOException {
        // Si el disco es de una version anterior del programa, que solo guardaba el superbloque, se
        // marcan como ocupados los bloques reservados para las estructuras del sistema.
        if (bloques.ocupados() == 0 && inodos.ocupados() == 0) {
            for (int bloque = 0; bloque < inicioDatos; bloque++) {
                bloques.marcar(bloque, true);
            }
            bloques.guardar();
        }
        for (int bloque = 0; bloque < inicioDatos; bloque++) {
            if (!bloques.estaOcupado(bloque)) {
                throw new IOException("Bloque de metadatos sin reservar: " + bloque);
            }
        }
        if (inodos.ocupados() == 0) {
            inodos.reservar(Inode.Tipo.DIRECTORIO, 0, 0, 077);
        }
        leerDirectorio(INODO_RAIZ);
    }

    public synchronized Directory leerDirectorio(int numero) throws IOException {
        exigirDirectorio(numero);
        return Directory.deserializar(leer(numero));
    }

    public synchronized void guardarDirectorio(int numero, Directory directorio) throws IOException {
        exigirDirectorio(numero);
        escribir(numero, directorio.serializar());
    }

    private void exigirDirectorio(int numero) throws IOException {
        if (inodos.leer(numero).tipo() != Inode.Tipo.DIRECTORIO) {
            throw new IOException("El i-nodo " + numero + " no es un directorio");
        }
    }

    public synchronized void crearEntrada(int padre, String nombre, Inode.Tipo tipo,
            int duenio, int grupo, int permisos) throws IOException {
        Directory directorio = leerDirectorio(padre);
        if (directorio.buscar(nombre) != null) {
            throw new IOException("Ya existe una entrada con ese nombre");
        }
        try {
            DirectoryEntry.validarNombre(nombre);
        } catch (IllegalArgumentException error) {
            throw new IOException(error.getMessage(), error);
        }

        Inode nuevo = crear(tipo, duenio, grupo, permisos);
        directorio.agregar(new DirectoryEntry(nombre, nuevo.numero()));
        try {
            guardarDirectorio(padre, directorio);
        } catch (IOException error) {
            try {
                // Si guardar la carpeta fallo, se revisa si la entrada nueva alcanzo a quedar
                // guardada. Si no quedo, se borra el i-nodo recien creado para no dejarlo perdido
                // en el disco.
                if (leerDirectorio(padre).buscar(nombre) == null) {
                    eliminar(nuevo.numero());
                }
            } catch (IOException restauracion) {
                error.addSuppressed(restauracion);
            }
            throw error;
        }
    }

    public synchronized void moverEntrada(int padreOrigen, String nombreOrigen, int padreDestino,
            String nombreDestino) throws IOException {
        Directory origen = leerDirectorio(padreOrigen);
        DirectoryEntry entrada = origen.buscar(nombreOrigen);
        if (entrada == null) {
            throw new IOException("No existe la entrada de origen: " + nombreOrigen);
        }
        boolean mismaCarpeta = padreOrigen == padreDestino;
        Directory destino = mismaCarpeta ? origen : leerDirectorio(padreDestino);
        if (mismaCarpeta && nombreOrigen.equals(nombreDestino)) {
            return;
        }
        if (destino.buscar(nombreDestino) != null) {
            throw new IOException("Ya existe una entrada de destino: " + nombreDestino);
        }
        DirectoryEntry nueva = new DirectoryEntry(nombreDestino, entrada.inodo());
        if (mismaCarpeta) {
            origen.eliminar(nombreOrigen);
            origen.agregar(nueva);
            guardarDirectorio(padreOrigen, origen);
            return;
        }

        destino.agregar(nueva);
        try {
            // Primero se agrega el nombre en la carpeta de destino y despues se quita de la carpeta
            // de origen. Asi, si algo falla a mitad de camino, el archivo nunca se queda sin una
            // entrada que apunte a el.
            guardarDirectorio(padreDestino, destino);
            origen.eliminar(nombreOrigen);
            guardarDirectorio(padreOrigen, origen);
        } catch (IOException error) {
            try {
                Directory guardado = leerDirectorio(padreDestino);
                if (leerDirectorio(padreOrigen).buscar(nombreOrigen) != null
                        && guardado.eliminar(nombreDestino) != null) {
                    guardarDirectorio(padreDestino, guardado);
                }
            } catch (IOException restauracion) {
                error.addSuppressed(restauracion);
            }
            throw error;
        }
    }

    public synchronized void enlazarArchivo(int numero, int padre, String nombre) throws IOException {
        Inode archivo = inodos.leer(numero);
        if (archivo.tipo() != Inode.Tipo.ARCHIVO) {
            throw new IOException("Solo se pueden enlazar archivos");
        }
        if (archivo.enlaces() < 1 || archivo.enlaces() == Integer.MAX_VALUE) {
            throw new IOException("Cantidad de enlaces invalida o agotada");
        }
        Directory directorio = leerDirectorio(padre);
        directorio.agregar(new DirectoryEntry(nombre, numero));
        inodos.guardar(archivo.conEnlaces(archivo.enlaces() + 1));
        try {
            guardarDirectorio(padre, directorio);
        } catch (IOException error) {
            try {
                // Si guardar la carpeta fallo, se revisa si el enlace nuevo alcanzo a quedar
                // guardado. Si no quedo, el contador de enlaces del archivo vuelve a su valor
                // anterior.
                if (leerDirectorio(padre).buscar(nombre) == null) {
                    inodos.guardar(archivo);
                }
            } catch (IOException restauracion) {
                error.addSuppressed(restauracion);
            }
            throw error;
        }
    }

    public synchronized void borrarEntrada(int padre, String nombre) throws IOException {
        Directory directorio = leerDirectorio(padre);
        DirectoryEntry entrada = directorio.buscar(nombre);
        if (entrada == null) {
            throw new IOException("No existe la entrada: " + nombre);
        }
        Inode inodo = inodos.leer(entrada.inodo());
        if (inodo.numero() == INODO_RAIZ || (inodo.tipo() == Inode.Tipo.DIRECTORIO
                && !leerDirectorio(inodo.numero()).listar().isEmpty())) {
            throw new IOException("No se puede eliminar la raiz ni un directorio con entradas");
        }
        if (inodo.enlaces() == 1 && archivosAbiertos.estaAbierto(inodo.numero())) {
            throw new IOException("No se puede borrar el ultimo enlace de un archivo abierto");
        }
        directorio.eliminar(nombre);
        guardarDirectorio(padre, directorio);
        if (inodo.enlaces() > 1) {
            inodos.guardar(inodo.conEnlaces(inodo.enlaces() - 1));
        } else {
            eliminar(inodo.numero());
        }
    }

    public synchronized Inode crear(Inode.Tipo tipo, int duenio, int grupo, int permisos) throws IOException {
        return inodos.reservar(tipo, duenio, grupo, permisos);
    }

    public synchronized Inode consultar(int numero) throws IOException {
        return inodos.leer(numero);
    }

    // Cambia el dueno, el grupo y los permisos de un i-nodo y lo guarda en la tabla de i-nodos.
    // Quien lo llama decide que valores cambian, y los que no cambian se pasan tal como estaban.
    public synchronized void cambiarAtributos(int numero, int duenio, int grupo, int permisos) throws IOException {
        Inode actual = inodos.leer(numero);
        inodos.guardar(actual.conAtributos(duenio, grupo, permisos));
    }

    // Devuelve el i-nodo inicial y, si es una carpeta, todos los que hay dentro de ella en
    // cualquier nivel, recorriendolos nivel por nivel. Lo usan chown -R y chgrp -R. Se lleva la
    // cuenta de los i-nodos ya visitados para no repetir uno que aparezca en dos carpetas.
    public synchronized List<Integer> recorrer(int inicio) throws IOException {
        List<Integer> resultado = new ArrayList<>();
        Set<Integer> visitados = new HashSet<>();
        ArrayDeque<Integer> pendientes = new ArrayDeque<>();
        pendientes.add(inicio);
        while (!pendientes.isEmpty()) {
            int numero = pendientes.removeFirst();
            if (!visitados.add(numero)) {
                continue;
            }
            resultado.add(numero);
            if (inodos.leer(numero).tipo() == Inode.Tipo.DIRECTORIO) {
                for (DirectoryEntry entrada : leerDirectorio(numero).listar()) {
                    pendientes.addLast(entrada.inodo());
                }
            }
        }
        return resultado;
    }

    public synchronized OpenFileTable.Apertura abrirArchivo(int numero) throws IOException {
        if (inodos.leer(numero).tipo() != Inode.Tipo.ARCHIVO) {
            throw new IOException("La ruta no corresponde a un archivo");
        }
        return archivosAbiertos.abrir(numero);
    }

    public int cantidadArchivosAbiertos() {
        return archivosAbiertos.cantidadArchivos();
    }

    // Devuelve cuantas veces esta abierto el archivo en este momento. Si devuelve 0, el archivo
    // esta cerrado.
    public int vecesAbierto(int numero) {
        return archivosAbiertos.aperturas(numero);
    }

    // Devuelve en orden los numeros de los bloques de datos del i-nodo, incluidos los que se
    // encuentran a traves del bloque indirecto. Sirve para mostrar donde esta guardado un archivo.
    public synchronized int[] bloquesDeDatos(int numero) throws IOException {
        return bloquesDe(inodos.leer(numero));
    }

    public synchronized byte[] leer(int numero) throws IOException {
        Inode inodo = inodos.leer(numero);
        int[] indices = bloquesDe(inodo);
        byte[] contenido = new byte[inodo.tamanio()];
        int offset = 0;
        for (int bloque : indices) {
            int longitud = Math.min(tamanioBloque, contenido.length - offset);
            System.arraycopy(disk.readBlock(bloque), 0, contenido, offset, longitud);
            offset += longitud;
        }
        return contenido;
    }

    public synchronized void escribir(int numero, byte[] contenido) throws IOException {
        int cantidad = bloquesPara(contenido.length);
        if (cantidad > capacidadEnBloques()) {
            throw new IOException("El contenido supera la capacidad de un i-nodo");
        }
        Inode anterior = inodos.leer(numero);
        int[] bloquesAnteriores = bloquesDe(anterior);
        boolean necesitaIndirecto = cantidad > Inode.PUNTEROS_DIRECTOS;
        int[] reserva = reservarBloques(cantidad + (necesitaIndirecto ? 1 : 0));
        int indirecto = necesitaIndirecto ? reserva[cantidad] : 0;
        try {
            for (int pos = 0; pos < cantidad; pos++) {
                int inicio = pos * tamanioBloque;
                int fin = Math.min(inicio + tamanioBloque, contenido.length);
                disk.writeBlock(reserva[pos], Arrays.copyOfRange(contenido, inicio, fin));
            }
            if (necesitaIndirecto) {
                ByteBuffer indice = ByteBuffer.allocate(tamanioBloque);
                for (int pos = Inode.PUNTEROS_DIRECTOS; pos < cantidad; pos++) {
                    indice.putInt(reserva[pos]);
                }
                disk.writeBlock(indirecto, indice.array());
            }
            bloques.guardar();
            inodos.guardar(anterior.conContenido(contenido.length, reserva, indirecto));
        } catch (IOException error) {
            cambiarBloques(reserva, false);
            try {
                inodos.guardar(anterior);
                bloques.guardar();
            } catch (IOException restauracion) {
                error.addSuppressed(restauracion);
            }
            throw error;
        }
        liberarBloques(bloquesAnteriores, anterior.indirecto());
    }

    public synchronized void eliminar(int numero) throws IOException {
        Inode inodo = inodos.leer(numero);
        if (numero == INODO_RAIZ && inodo.tipo() == Inode.Tipo.DIRECTORIO) {
            throw new IOException("No se puede eliminar el directorio raiz");
        }
        int[] datos = bloquesDe(inodo);
        inodos.liberar(numero);
        liberarBloques(datos, inodo.indirecto());
    }

    public synchronized long espacioUsado() {
        return (long) bloques.ocupados() * tamanioBloque;
    }

    public synchronized long espacioLibre() {
        return disk.getSuperBlock().getDiskSize() - espacioUsado();
    }

    public synchronized int inodosOcupados() {
        return inodos.ocupados();
    }

    private int[] reservarBloques(int cantidad) throws IOException {
        int[] reserva = new int[cantidad];
        int desde = inicioDatos;
        for (int pos = 0; pos < cantidad; pos++) {
            int libre = bloques.buscarLibre(desde);
            if (libre < 0) {
                throw new IOException("Espacio insuficiente para guardar el contenido");
            }
            reserva[pos] = libre;
            desde = libre + 1;
        }
        cambiarBloques(reserva, true);
        return reserva;
    }

    private void liberarBloques(int[] datos, int indirecto) throws IOException {
        if (datos.length == 0 && indirecto == 0) {
            return;
        }
        cambiarBloques(datos, false);
        if (indirecto != 0) {
            bloques.marcar(indirecto, false);
        }
        try {
            bloques.guardar();
        } catch (IOException error) {
            cambiarBloques(datos, true);
            if (indirecto != 0) {
                bloques.marcar(indirecto, true);
            }
            throw error;
        }
    }

    private void cambiarBloques(int[] indices, boolean ocupado) {
        for (int bloque : indices) {
            bloques.marcar(bloque, ocupado);
        }
    }

    private int[] bloquesDe(Inode inodo) throws IOException {
        int cantidad = bloquesPara(inodo.tamanio());
        if (inodo.tamanio() < 0 || cantidad > capacidadEnBloques()) {
            throw new IOException("Tamano invalido en i-nodo " + inodo.numero());
        }
        int[] resultado = Arrays.copyOf(inodo.directos(), cantidad);
        Set<Integer> visitados = new HashSet<>();
        if (cantidad > Inode.PUNTEROS_DIRECTOS) {
            validarPuntero(inodo.indirecto(), visitados);
            ByteBuffer indice = ByteBuffer.wrap(disk.readBlock(inodo.indirecto()));
            for (int pos = Inode.PUNTEROS_DIRECTOS; pos < cantidad; pos++) {
                resultado[pos] = indice.getInt();
            }
        } else if (inodo.indirecto() != 0) {
            throw new IOException("Puntero indirecto inesperado en i-nodo " + inodo.numero());
        }
        for (int bloque : resultado) {
            validarPuntero(bloque, visitados);
        }
        return resultado;
    }

    private void validarPuntero(int bloque, Set<Integer> visitados) throws IOException {
        if (bloque < inicioDatos || bloque >= disk.getSuperBlock().getTotalBloques()
                || !bloques.estaOcupado(bloque) || !visitados.add(bloque)) {
            throw new IOException("Puntero de datos invalido: " + bloque);
        }
    }

    private int bloquesPara(int bytes) {
        return (int) ((bytes + (long) tamanioBloque - 1) / tamanioBloque);
    }

    private int capacidadEnBloques() {
        return Inode.PUNTEROS_DIRECTOS + tamanioBloque / Integer.BYTES;
    }
}
