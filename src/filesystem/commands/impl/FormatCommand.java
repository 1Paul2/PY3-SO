package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Scanner;

import filesystem.commands.Command;
import filesystem.disk.Disk;
import filesystem.disk.SuperBlock;
import filesystem.terminal.GestorTerminales;
import filesystem.terminal.Session;
import filesystem.users.UserManager;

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
        // Formatear cambia el disco de todas las terminales: solo lo puede hacer la
        // terminal principal y cuando no hay otras terminales usando el disco.
        if (!session.isPrincipal()) {
            Mensajes.error("format: solo se puede usar en la terminal principal");
            return;
        }
        if (GestorTerminales.get().cantidadAbiertas() > 0) {
            Mensajes.error("format: cierre primero las demas terminales (exit en cada una)");
            return;
        }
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
            Mensajes.error("El nombre del sistema de archivos no puede pasar de 32 caracteres.");
            return;
        }

        Integer tamanioMB = pedirNumero(entrada,
                "Tamano del disco en MB (" + TAMANIO_MIN_MB + "-" + TAMANIO_MAX_MB + ") [10]: ", 10);
        if (tamanioMB == null) {
            return;
        }
        if (tamanioMB < TAMANIO_MIN_MB || tamanioMB > TAMANIO_MAX_MB) {
            Mensajes.error("El tamano debe estar entre " + TAMANIO_MIN_MB + " y " + TAMANIO_MAX_MB + " MB.");
            return;
        }

        Integer tamanioBloque = pedirNumero(entrada,
                "Tamano de bloque en bytes (512, 1024, 2048 o 4096) [1024]: ", 1024);
        if (tamanioBloque == null) {
            return;
        }
        if (!esTamanioBloqueValido(tamanioBloque)) {
            Mensajes.error("El tamano de bloque debe ser 512, 1024, 2048 o 4096.");
            return;
        }

        // Si el archivo ya existe, se borrara todo su contenido: pedir confirmacion.
        if (new File(ruta).exists()) {
            String respuesta = pedir(entrada,
                    "El archivo " + ruta + " ya existe y se borrara todo su contenido. Continuar? (s/n): ", "n");
            if (respuesta == null || !respuesta.equalsIgnoreCase("s")) {
                Mensajes.aviso("Formateo cancelado.");
                return;
            }
        }

        char[] contrasena = pedirContrasenaRoot(session);
        if (contrasena == null) {
            return;
        }

        int totalBloques = (int) ((long) tamanioMB * BYTES_POR_MB / tamanioBloque);
        SuperBlock superBlock = new SuperBlock(nombreFS, totalBloques, tamanioBloque);
        try {
            session.cerrarDisco();
            session.montar(Disk.crear(ruta, superBlock));
            try {
                new UserManager(session.getFileSystem()).inicializarRoot(contrasena);
                // Deja a root con la sesion iniciada y lo lleva a su HOME (/root):
                // quien formatea el disco es el administrador y sigue trabajando como root.
                // Se hace antes del finally, que borra la contrasena de la memoria.
                session.cambiarUsuario("root", contrasena);
            } catch (IOException error) {
                try {
                    session.cerrarDisco();
                } catch (IOException cierre) {
                    error.addSuppressed(cierre);
                }
                throw error;
            }
        } catch (IOException error) {
            Mensajes.error("Error al formatear el disco: " + error.getMessage());
            return;
        } finally {
            Arrays.fill(contrasena, '\0');
        }

        // Mostrar como quedo el disco.
        mostrarResumen(ruta, superBlock);
    }

    private char[] pedirContrasenaRoot(Session session) {
        char[] contrasena = session.leerContrasena("Contrasena de root: ");
        if (contrasena == null || contrasena.length == 0) {
            Mensajes.error("Formateo cancelado: la contrasena de root es obligatoria.");
            return null;
        }
        char[] confirmacion = session.leerContrasena("Confirmar contrasena de root: ");
        boolean coincide = Arrays.equals(contrasena, confirmacion);
        if (confirmacion != null) {
            Arrays.fill(confirmacion, '\0');
        }
        if (!coincide) {
            Arrays.fill(contrasena, '\0');
            Mensajes.error("Formateo cancelado: las contrasenas no coinciden.");
            return null;
        }
        return contrasena;
    }

    /**
     * Muestra un mensaje y lee la respuesta. Devuelve el valor por defecto si
     * la respuesta esta vacia, o null si ya no hay entrada (por ejemplo, Ctrl+Z).
     */
    private String pedir(Scanner entrada, String mensaje, String porDefecto) {
        System.out.print(mensaje);
        if (!entrada.hasNextLine()) {
            System.out.println();
            Mensajes.aviso("Formateo cancelado.");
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
            Mensajes.error("\"" + respuesta + "\" no es un numero valido.");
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

    // Correccion - Poll: quito los espacios de relleno entre cada etiqueta y su valor.
    // Imprime la configuracion del volumen y en que bloques quedo cada zona.
    private void mostrarResumen(String ruta, SuperBlock sb) {
        Mensajes.exito("Disco formateado correctamente.");
        System.out.println("  Archivo: " + ruta);
        System.out.println("  Sistema de archivos: " + sb.getNombreFS());
        System.out.println("  Tamano: " + sb.getDiskSize() / BYTES_POR_MB + " MB ("
                + sb.getDiskSize() + " bytes)");
        System.out.println("  Estrategia: " + SuperBlock.NOMBRE_ESTRATEGIA);
        System.out.println("  Tamano de bloque: " + sb.getTamanioBloque() + " bytes");
        System.out.println("  Total de bloques: " + sb.getTotalBloques());
        System.out.println("  Total de i-nodos: " + sb.getTotalInodos());
        System.out.println("Distribucion de los bloques:");
        System.out.println("  " + rango(0, 0) + "MBR / superbloque");
        System.out.println(
                "  " + rango(sb.getInicioBitmapBloques(), sb.getInicioBitmapInodos() - 1) + "Bitmap de bloques");
        System.out
                .println("  " + rango(sb.getInicioBitmapInodos(), sb.getInicioTablaInodos() - 1) + "Bitmap de i-nodos");
        System.out.println("  " + rango(sb.getInicioTablaInodos(), sb.getInicioDatos() - 1) + "Tabla de i-nodos");
        System.out.println("  " + rango(sb.getInicioDatos(), sb.getTotalBloques() - 1) + "Datos");
    }

    // Correccion - Poll: el rango ya no se rellena con espacios para alinear columnas.
    // Texto "Bloque inicio: " o "Bloques inicio - fin: " para la lista de zonas del disco.
    private String rango(int inicio, int fin) {
        return (inicio == fin) ? "Bloque " + inicio + ": " : "Bloques " + inicio + " - " + fin + ": ";
    }
}
