package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.User;

public class MkdirCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length == 0) {
            Mensajes.aviso("Uso: mkdir <ruta> [ruta...]");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("mkdir: no hay un disco activo");
            return;
        }
        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            Mensajes.error("mkdir: no hay una sesion de usuario activa");
            return;
        }

        for (String ruta : args) {
            try {
                PathResolver.Destino destino = PathResolver.resolverDestino(fs, session.getDirectorioActual(), ruta);
                // Crear dentro de una carpeta requiere poder llegar a ella, escribir en ella (2) y entrar a ella (1).
                Permisos.exigirCamino(session, fs, destino.padre());
                Permisos.exigir(session, fs.consultar(destino.padre().inodo()), Permisos.ESCRIBIR | Permisos.EJECUTAR);
                // La carpeta nueva es de quien la crea y de su grupo principal.
                // Permisos 75: el dueno puede todo y su grupo puede entrar y listar.
                fs.crearEntrada(destino.padre().inodo(), destino.nombre(), Inode.Tipo.DIRECTORIO,
                        usuario.getUid(), usuario.getGid(), 075);
            } catch (IOException error) {
                Mensajes.error("mkdir: " + ruta + ": " + error.getMessage());
            }
        }
    }
}
