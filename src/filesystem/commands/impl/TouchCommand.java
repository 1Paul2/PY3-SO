package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Destino;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.User;

public class TouchCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            Mensajes.aviso("Uso: touch <ruta>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("touch: no hay un disco activo");
            return;
        }
        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            Mensajes.error("touch: no hay una sesion de usuario activa");
            return;
        }

        String ruta = args[0];
        if (ruta.endsWith("/")) {
            Mensajes.error("touch: la ruta de un archivo no puede terminar en /");
            return;
        }
        try {
            Destino destino = PathResolver.resolverDestino(fs, session.getDirectorioActual(), ruta);
            // Crear dentro de una carpeta requiere poder llegar a ella, escribir en ella (2) y entrar a ella (1).
            Permisos.exigirCamino(session, fs, destino.padre());
            Permisos.exigir(session, fs.consultar(destino.padre().inodo()), Permisos.ESCRIBIR | Permisos.EJECUTAR);
            // El archivo nuevo es de quien lo crea y de su grupo principal.
            // Permisos 64: el dueno puede leer y escribir y su grupo solo leer.
            fs.crearEntrada(destino.padre().inodo(), destino.nombre(), Inode.Tipo.ARCHIVO,
                    usuario.getUid(), usuario.getGid(), 064);
            Mensajes.exito("Archivo creado");
        } catch (IOException error) {
            Mensajes.error("touch: " + ruta + ": " + error.getMessage());
        }
    }
}
