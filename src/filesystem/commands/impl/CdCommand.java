package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.terminal.Session;
import filesystem.users.Permisos;

public class CdCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            Mensajes.aviso("Uso: cd <ruta>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("cd: no hay un disco activo");
            return;
        }
        try {
            Ubicacion destino = PathResolver.resolver(fs, session.getDirectorioActual(), args[0]);
            PathResolver.exigirDirectorio(fs, destino);
            // Entrar a una carpeta requiere el permiso de ejecucion (1) sobre ella
            // y sobre cada carpeta del camino.
            Permisos.exigirCamino(session, fs, destino);
            Permisos.exigir(session, fs.consultar(destino.inodo()), Permisos.EJECUTAR);
            session.setDirectorioActual(destino);
        } catch (IOException error) {
            Mensajes.error("cd: " + error.getMessage());
        }
    }
}
