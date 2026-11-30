package filesystem.commands.impl;

import java.io.IOException;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.structures.Inode;
import filesystem.terminal.Session;

public class MkdirCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length == 0) {
            System.out.println("Uso: mkdir <ruta> [ruta...]");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            System.out.println("mkdir: no hay un disco activo");
            return;
        }

        for (String ruta : args) {
            try {
                PathResolver.Destino destino = PathResolver.resolverDestino(fs, session.getDirectorioActual(), ruta);
                fs.crearEntrada(destino.padre().inodo(), destino.nombre(), Inode.Tipo.DIRECTORIO, 0, 0, 075);
            } catch (IOException error) {
                System.out.println("mkdir: " + ruta + ": " + error.getMessage());
            }
        }
    }
}
