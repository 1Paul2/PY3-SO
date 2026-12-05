package filesystem.commands.impl;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.structures.TablaArchivosTerminal;
import filesystem.terminal.Session;
import filesystem.users.Permisos;

public class CatCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            System.out.println("Uso: cat <archivo>");
            return;
        }
        if (session.getUsuarioActual() == null) {
            System.out.println("cat: se requiere una sesion de usuario activa");
            return;
        }

        FileSystem fs = session.getFileSystem();
        try {
            synchronized (fs) {
                var ubicacion = PathResolver.resolver(fs, session.getDirectorioActual(), args[0], session);
                Permisos.exigirCamino(session, fs, ubicacion);
                Permisos.exigir(session, fs.consultar(ubicacion.inodo()), Permisos.LEER);
                try (TablaArchivosTerminal.Abierto apertura = session.abrirArchivo(ubicacion)) {
                    System.out.print(new String(fs.leer(ubicacion.inodo()), StandardCharsets.UTF_8));
                }
            }
        } catch (IOException error) {
            System.out.println("cat: " + error.getMessage());
        }
    }
}
