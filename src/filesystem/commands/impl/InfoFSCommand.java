package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.util.Locale;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.disk.SuperBlock;
import filesystem.terminal.Session;

/**
 * Comando infoFS, que muestra la informacion del sistema de archivos: el nombre, el tamano, el
 * espacio usado y el espacio disponible. Estos datos salen del superbloque, que es el bloque de
 * control del volumen, y del mapa de bits de bloques, que marca cuales bloques estan ocupados.
 */
public class InfoFSCommand implements Command {
    private static final double BYTES_POR_MB = 1024 * 1024;

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 0) {
            Mensajes.aviso("Uso: infoFS");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("infoFS: no hay un disco activo");
            return;
        }

        SuperBlock sb = session.getDisk().getSuperBlock();
        long total = sb.getDiskSize();
        long usado;
        long libre;
        int inodosUsados;
        synchronized (fs) {
            usado = fs.espacioUsado();
            libre = fs.espacioLibre();
            inodosUsados = fs.inodosOcupados();
        }
        System.out.println("Nombre del FileSystem: " + sb.getNombreFS());
        System.out.println("Tamano: " + megas(total));
        System.out.println("Espacio utilizado: " + megas(usado) + porcentaje(usado, total));
        System.out.println("Disponible: " + megas(libre) + porcentaje(libre, total));
        mostrarDetalle(sb, usado, inodosUsados);
    }

    // Muestra un detalle que permite comprobar los numeros de arriba con las estructuras del disco.
    // El espacio usado se calcula contando los bloques marcados como ocupados en el mapa de bits y
    // multiplicandolos por el tamano de bloque.
    private void mostrarDetalle(SuperBlock sb, long usado, int inodosUsados) {
        int totalBloques = sb.getTotalBloques();
        int bloquesUsados = (int) (usado / sb.getTamanioBloque());
        System.out.println();
        System.out.println("Estrategia: " + SuperBlock.NOMBRE_ESTRATEGIA);
        System.out.println("Tamano de bloque: " + sb.getTamanioBloque() + " bytes");
        System.out.println("Bloques: " + bloquesUsados + " usados, "
                + (totalBloques - bloquesUsados) + " libres, " + totalBloques + " en total");
        System.out.println("I-nodos: " + inodosUsados + " usados, "
                + (sb.getTotalInodos() - inodosUsados) + " libres, " + sb.getTotalInodos() + " en total");
        System.out.println("Formateado el: " + Fechas.texto(sb.getFechaFormato()));
        System.out.println("Distribucion de los bloques:");
        System.out.println("  " + rango(0, 0) + "MBR / superbloque");
        System.out.println("  " + rango(sb.getInicioBitmapBloques(), sb.getInicioBitmapInodos() - 1)
                + "Mapa de bits de bloques");
        System.out.println("  " + rango(sb.getInicioBitmapInodos(), sb.getInicioTablaInodos() - 1)
                + "Mapa de bits de i-nodos");
        System.out.println("  " + rango(sb.getInicioTablaInodos(), sb.getInicioDatos() - 1) + "Tabla de i-nodos");
        System.out.println("  " + rango(sb.getInicioDatos(), totalBloques - 1) + "Datos");
    }

    // Arma el texto de un rango de bloques. Si es un solo bloque dice Bloque y el numero, y si son
    // varios dice Bloques con el primero y el ultimo.
    private String rango(int desde, int hasta) {
        return desde == hasta ? "Bloque " + desde + ": " : "Bloques " + desde + " - " + hasta + ": ";
    }

    // Convierte una cantidad de bytes en megabytes y muestra tambien los bytes exactos, para que el
    // numero se pueda comprobar. Por ejemplo, 3407872 bytes se muestra como 3.25 MB seguido de los
    // bytes.
    static String megas(long bytes) {
        return String.format(Locale.ROOT, "%.2f MB (%d bytes)", bytes / BYTES_POR_MB, bytes);
    }

    // Calcula que porcentaje del total representa una parte y lo devuelve listo para mostrarlo
    // despues de una coma.
    static String porcentaje(long parte, long total) {
        return String.format(Locale.ROOT, ", %.1f%%", total == 0 ? 0.0 : parte * 100.0 / total);
    }
}
