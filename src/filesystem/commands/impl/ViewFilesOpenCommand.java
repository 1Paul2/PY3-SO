package filesystem.commands.impl;

import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.terminal.Session;

public class ViewFilesOpenCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 0) {
            System.out.println("Uso: viewFilesOpen");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            System.out.println("viewFilesOpen: no hay un disco activo");
            return;
        }
        System.out.println("Total de archivos abiertos: " + fs.cantidadArchivosAbiertos());
    }
}
