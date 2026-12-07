package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.util.List;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.structures.TablaArchivosTerminal.Entrada;
import filesystem.terminal.Session;

/**
 * Muestra las dos tablas de archivos abiertos (Silberschatz 14.2): el total de
 * archivos abiertos en todo el sistema, sumando todas las terminales, y la
 * lista de lo que tiene abierto esta terminal.
 */
public class ViewFilesOpenCommand implements Command {
    // Correccion - Poll: separo los datos de cada archivo abierto con comas en vez de dobles espacios.
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 0) {
            Mensajes.aviso("Uso: viewFilesOpen");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("viewFilesOpen: no hay un disco activo");
            return;
        }
        System.out.println("Total de archivos abiertos: " + fs.cantidadArchivosAbiertos());

        List<Entrada> propios = session.getArchivosAbiertos().entradas();
        System.out.println("Abiertos en esta terminal: " + propios.size());
        for (Entrada entrada : propios) {
            System.out.printf("  descriptor %d, i-nodo %d, %s (desde %s)%n", entrada.descriptor(),
                    entrada.inodo(), entrada.ruta(), Fechas.texto(entrada.abierto()));
        }
    }
}
