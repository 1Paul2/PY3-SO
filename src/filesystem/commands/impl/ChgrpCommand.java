package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.List;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.Group;
import filesystem.users.User;
import filesystem.users.UserManager;

/**
 * Comando chgrp, que cambia el grupo de un archivo o de una carpeta. Si se usa con la opcion -R,
 * tambien cambia el grupo de todo lo que esta dentro de la carpeta. Lo puede usar root, o el dueno
 * del archivo siempre que pertenezca al grupo nuevo. Asi nadie puede darle acceso a un grupo del
 * que no forma parte.
 */
public class ChgrpCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        boolean recursivo = args.length == 3 && args[0].equals("-R");
        boolean simple = args.length == 2 && !args[0].startsWith("-");
        if (!recursivo && !simple) {
            Mensajes.aviso("Uso: chgrp [-R] <grupo> <ruta>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("chgrp: no hay un disco activo");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null) {
            Mensajes.error("chgrp: no hay una sesion de usuario activa");
            return;
        }
        String nombreGrupo = recursivo ? args[1] : args[0];
        String ruta = recursivo ? args[2] : args[1];

        try {
            UserManager manager = new UserManager(fs);
            Group nuevoGrupo = manager.cargar().grupos().stream()
                    .filter(grupo -> grupo.getNombre().equals(nombreGrupo))
                    .findFirst().orElse(null);
            if (nuevoGrupo == null) {
                Mensajes.error("chgrp: el grupo no existe: " + nombreGrupo);
                return;
            }
            if (!actor.isRoot() && !session.perteneceAGrupo(nuevoGrupo.getGid())) {
                Mensajes.error("chgrp: no perteneces al grupo " + nombreGrupo);
                return;
            }

            Ubicacion destino = PathResolver.resolver(fs, session.getDirectorioActual(), ruta);
            Permisos.exigirCamino(session, fs, destino);
            int reservado = manager.inodoDelRegistro();
            if (destino.inodo() == reservado) {
                Mensajes.error("chgrp: " + ruta + " es un archivo reservado del sistema");
                return;
            }
            if (!actor.isRoot() && fs.consultar(destino.inodo()).duenio() != actor.getUid()) {
                Mensajes.error("chgrp: solo el dueno o root pueden cambiar el grupo");
                return;
            }

            // Sin la opcion -R solo se cambia la ruta indicada. Con -R se cambia esa ruta y todo lo
            // que contiene.
            List<Integer> afectados = recursivo ? fs.recorrer(destino.inodo()) : List.of(destino.inodo());
            int cambiados = 0;
            int omitidos = 0;
            for (int numero : afectados) {
                if (numero == reservado) {
                    continue;
                }
                Inode inodo = fs.consultar(numero);
                // Un usuario normal solo puede cambiar lo que es suyo, asi que lo que pertenece a
                // otros se deja igual y se sigue con lo demas.
                if (!actor.isRoot() && inodo.duenio() != actor.getUid()) {
                    omitidos++;
                    continue;
                }
                // Se mantienen el dueno y los permisos, y solo cambia el grupo.
                fs.cambiarAtributos(numero, inodo.duenio(), nuevoGrupo.getGid(), inodo.permisos());
                cambiados++;
            }
            if (!recursivo) {
                Mensajes.exito("Grupo actualizado");
            } else {
                Mensajes.exito("Grupo actualizado en " + cambiados + " elementos"
                        + (omitidos > 0 ? " (" + omitidos + " omitidos por no ser tuyos)" : ""));
            }
        } catch (IOException error) {
            Mensajes.error("chgrp: " + error.getMessage());
        }
    }
}
