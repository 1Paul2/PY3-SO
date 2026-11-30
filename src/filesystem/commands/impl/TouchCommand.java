package filesystem.commands.impl;

import java.io.IOException;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Destino;
import filesystem.structures.Inode;
import filesystem.terminal.Session;

public class TouchCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            System.out.println("Uso: touch <ruta>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            System.out.println("touch: no hay un disco activo");
            return;
        }

        String ruta = args[0];
        if (ruta.endsWith("/")) {
            System.out.println("touch: la ruta de un archivo no puede terminar en /");
            return;
        }
        try {
            Destino destino = PathResolver.resolverDestino(fs, session.getDirectorioActual(), ruta);
            fs.crearEntrada(destino.padre().inodo(), destino.nombre(), Inode.Tipo.ARCHIVO, 0, 0, 064);
            System.out.println("Archivo creado");
        } catch (IOException error) {
            System.out.println("touch: " + ruta + ": " + error.getMessage());
        }
    }
}
