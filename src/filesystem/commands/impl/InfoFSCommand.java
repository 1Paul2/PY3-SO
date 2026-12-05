package filesystem.commands.impl;

import java.util.Locale;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.disk.SuperBlock;
import filesystem.terminal.Session;

/**
 * Muestra la informacion del sistema de archivos: nombre, tamano, espacio
 * usado y disponible. Los datos salen del superbloque (bloque de control del
 * volumen, Silberschatz 14.2.1) y del mapa de bits de bloques (14.5.1).
 */
public class InfoFSCommand implements Command {
    private static final double BYTES_POR_MB = 1024 * 1024;

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 0) {
            System.out.println("Uso: infoFS");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            System.out.println("infoFS: no hay un disco activo");
            return;
        }

        SuperBlock sb = session.getDisk().getSuperBlock();
        long total = sb.getDiskSize();
        long usado;
        long libre;
        synchronized (fs) {
            usado = fs.espacioUsado();
            libre = fs.espacioLibre();
        }
        System.out.println("Nombre del FileSystem: " + sb.getNombreFS());
        System.out.println("Tamano:                " + megas(total));
        System.out.println("Espacio utilizado:     " + megas(usado) + porcentaje(usado, total));
        System.out.println("Disponible:            " + megas(libre) + porcentaje(libre, total));
    }

    // 3407872 bytes -> "3.25 MB (3407872 bytes)". Se muestran los bytes para que el numero se pueda comprobar.
    static String megas(long bytes) {
        return String.format(Locale.ROOT, "%.2f MB (%d bytes)", bytes / BYTES_POR_MB, bytes);
    }

    static String porcentaje(long parte, long total) {
        return String.format(Locale.ROOT, "  %.1f%%", total == 0 ? 0.0 : parte * 100.0 / total);
    }
}
