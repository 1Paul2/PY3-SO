package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Destino;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.UserManager;

public class LnCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 2 || args[1].endsWith("/")) {
            Mensajes.aviso("Uso: ln <archivo existente> <ruta del enlace>");
            return;
        }
        if (session.getUsuarioActual() == null) {
            Mensajes.error("ln: se requiere una sesion de usuario activa");
            return;
        }

        FileSystem fs = session.getFileSystem();
        try {
            synchronized (fs) {
                Ubicacion base = session.getDirectorioActual();
                Ubicacion origen = PathResolver.resolver(fs, base, args[0], session);
                Inode archivo = fs.consultar(origen.inodo());
                if (archivo.numero() == new UserManager(fs).inodoDelRegistro()) {
                    throw new IOException("El registro de cuentas es un archivo reservado");
                }
                Permisos.exigir(session, archivo, Permisos.LEER);

                Destino destino = PathResolver.resolverDestino(fs, base, args[1], session);
                Inode padre = fs.consultar(destino.padre().inodo());
                Permisos.exigir(session, padre, Permisos.ESCRIBIR | Permisos.EJECUTAR);
                fs.enlazarArchivo(archivo.numero(), padre.numero(), destino.nombre());
                Mensajes.exito("Enlace creado");
            }
        } catch (IOException | IllegalArgumentException error) {
            Mensajes.error("ln: " + error.getMessage());
        }
    }
}
