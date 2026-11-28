package filesystem.commands.impl;

import java.io.File;
import java.io.IOException;
import java.util.Scanner;

import filesystem.commands.Command;
import filesystem.disk.Disk;
import filesystem.disk.SuperBlock;
import filesystem.terminal.Session;

/**
 * Comando format: crea el disco virtual (archivo .fs) con el tamano que pide
 * el usuario, escribe el MBR / superbloque en el bloque 0 y deja el disco
 * abierto en la sesion.
 *
 * Configuracion del volumen:
 * - Estrategia de asignacion: indexada (i-nodos).
 * - Tamano de bloque: 512, 1024, 2048 o 4096 bytes.
 * - Distribucion: [MBR][bitmap de bloques][bitmap de i-nodos][tabla de
 * i-nodos][datos]
 */
public class FormatCommand implements Command {
    private static final int BYTES_POR_MB = 1024 * 1024;
    private static final int TAMANIO_MIN_MB = 1;
    private static final int TAMANIO_MAX_MB = 512;
    private static final int[] TAMANIOS_BLOQUE = { 512, 1024, 2048, 4096 };

    @Override
    public void execute(Session session, String[] args) {
        Scanner entrada = session.getEntrada();

        // Pedir los datos del disco. Si el usuario deja la respuesta vacia,
        // se usa el valor que aparece entre corchetes.
        String ruta = pedir(entrada, "Nombre del archivo del disco [miDiscoDuro.fs]: ", "miDiscoDuro.fs");
        if (ruta == null) {
            return;
        }
        if (!ruta.endsWith(".fs")) {
            ruta = ruta + ".fs";
        }

        String nombreFS = pedir(entrada, "Nombre del sistema de archivos [miFS]: ", "miFS");
        if (nombreFS == null) {
            return;
        }
        // El superbloque reserva 32 bytes para el nombre.
        if (nombreFS.getBytes().length > 32) {
            System.out.println("El nombre del sistema de archivos no puede pasar de 32 caracteres.");
            return;
        }

        Integer tamanioMB = pedirNumero(entrada,
                "Tamano del disco en MB (" + TAMANIO_MIN_MB + "-" + TAMANIO_MAX_MB + ") [10]: ", 10);
        if (tamanioMB == null) {
            return;
        }
        if (tamanioMB < TAMANIO_MIN_MB || tamanioMB > TAMANIO_MAX_MB) {
            System.out.println("El tamano debe estar entre " + TAMANIO_MIN_MB + " y " + TAMANIO_MAX_MB + " MB.");
            return;
        }

        Integer tamanioBloque = pedirNumero(entrada,
                "Tamano de bloque en bytes (512, 1024, 2048 o 4096) [1024]: ", 1024);
        if (tamanioBloque == null) {
            return;
        }
        if (!esTamanioBloqueValido(tamanioBloque)) {
            System.out.println("El tamano de bloque debe ser 512, 1024, 2048 o 4096.");
            return;
        }

        // Si el archivo ya existe, se borrara todo su contenido: pedir confirmacion.
        if (new File(ruta).exists()) {
            String respuesta = pedir(entrada,
                    "El archivo " + ruta + " ya existe y se borrara todo su contenido. Continuar? (s/n): ", "n");
            if (respuesta == null || !respuesta.equalsIgnoreCase("s")) {
                System.out.println("Formateo cancelado.");
                return;
            }
        }

        // Cerrar el disco que estuviera abierto antes de crear el nuevo.
        cerrarDiscoActual(session);

        // Crear el disco: archivo lleno de ceros con el MBR en el bloque 0.
        int totalBloques = (int) ((long) tamanioMB * BYTES_POR_MB / tamanioBloque);
        SuperBlock superBlock = new SuperBlock(nombreFS, totalBloques, tamanioBloque);
        try {
            Disk disk = Disk.crear(ruta, superBlock);
            session.setDisk(disk);
        } catch (IOException e) {
            System.out.println("Error al crear el disco: " + e.getMessage());
            return;
        }

        // Mostrar como quedo el disco.
        mostrarResumen(ruta, superBlock);
    }

    /**
     * Muestra un mensaje y lee la respuesta. Devuelve el valor por defecto si
     * la respuesta esta vacia, o null si ya no hay entrada (por ejemplo, Ctrl+Z).
     */
    private String pedir(Scanner entrada, String mensaje, String porDefecto) {
        System.out.print(mensaje);
        if (!entrada.hasNextLine()) {
            System.out.println();
            System.out.println("Formateo cancelado.");
            return null;
        }
        String respuesta = entrada.nextLine().trim();
        return respuesta.isEmpty() ? porDefecto : respuesta;
    }

    // Igual que pedir, pero convierte la respuesta en numero. Devuelve null si no
    // es un numero.
    private Integer pedirNumero(Scanner entrada, String mensaje, int porDefecto) {
        String respuesta = pedir(entrada, mensaje, String.valueOf(porDefecto));
        if (respuesta == null) {
            return null;
        }
        try {
            return Integer.parseInt(respuesta);
        } catch (NumberFormatException e) {
            System.out.println("\"" + respuesta + "\" no es un numero valido.");
            return null;
        }
    }

    private boolean esTamanioBloqueValido(int tamanio) {
        for (int valido : TAMANIOS_BLOQUE) {
            if (tamanio == valido) {
                return true;
            }
        }
        return false;
    }

    // Cierra el disco abierto en la sesion, si hay uno.
    private void cerrarDiscoActual(Session session) {
        if (session.getDisk() == null) {
            return;
        }
        try {
            session.getDisk().close();
        } catch (IOException e) {
            System.out.println("Aviso: no se pudo cerrar el disco anterior: " + e.getMessage());
        }
        session.setDisk(null);
    }

    // Imprime la configuracion del volumen y en que bloques quedo cada zona.
    private void mostrarResumen(String ruta, SuperBlock sb) {
        System.out.println("Disco formateado correctamente.");
        System.out.println("  Archivo:              " + ruta);
        System.out.println("  Sistema de archivos:  " + sb.getNombreFS());
        System.out.println("  Tamano:               " + sb.getDiskSize() / BYTES_POR_MB + " MB ("
                + sb.getDiskSize() + " bytes)");
        System.out.println("  Estrategia:           " + SuperBlock.NOMBRE_ESTRATEGIA);
        System.out.println("  Tamano de bloque:     " + sb.getTamanioBloque() + " bytes");
        System.out.println("  Total de bloques:     " + sb.getTotalBloques());
        System.out.println("  Total de i-nodos:     " + sb.getTotalInodos());
        System.out.println("Distribucion de los bloques:");
        System.out.println("  " + rango(0, 0) + "MBR / superbloque");
        System.out.println(
                "  " + rango(sb.getInicioBitmapBloques(), sb.getInicioBitmapInodos() - 1) + "Bitmap de bloques");
        System.out
                .println("  " + rango(sb.getInicioBitmapInodos(), sb.getInicioTablaInodos() - 1) + "Bitmap de i-nodos");
        System.out.println("  " + rango(sb.getInicioTablaInodos(), sb.getInicioDatos() - 1) + "Tabla de i-nodos");
        System.out.println("  " + rango(sb.getInicioDatos(), sb.getTotalBloques() - 1) + "Datos");
    }

    // Texto "inicio - fin" (o solo "inicio" si es un bloque) con ancho fijo para
    // alinear la tabla.
    private String rango(int inicio, int fin) {
        String texto = (inicio == fin) ? String.valueOf(inicio) : inicio + " - " + fin;
        return String.format("%-16s", texto);
    }
}
