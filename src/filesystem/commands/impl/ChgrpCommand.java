package filesystem.commands.impl;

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
 * chgrp [-R] <grupo> <ruta>: cambia el grupo de un archivo o carpeta.
 * Con -R tambien cambia el grupo de todo lo que esta dentro de la carpeta.
 * Puede usarlo root, o el dueno del archivo si pertenece al grupo nuevo
 * (asi nadie puede darle acceso a un grupo del que no forma parte).
 */
public class ChgrpCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        boolean recursivo = args.length == 3 && args[0].equals("-R");
        boolean simple = args.length == 2 && !args[0].startsWith("-");
        if (!recursivo && !simple) {
            System.out.println("Uso: chgrp [-R] <grupo> <ruta>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            System.out.println("chgrp: no hay un disco activo");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null) {
            System.out.println("chgrp: no hay una sesion de usuario activa");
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
                System.out.println("chgrp: el grupo no existe: " + nombreGrupo);
                return;
            }
            if (!actor.isRoot() && !session.perteneceAGrupo(nuevoGrupo.getGid())) {
                System.out.println("chgrp: no perteneces al grupo " + nombreGrupo);
                return;
            }

            Ubicacion destino = PathResolver.resolver(fs, session.getDirectorioActual(), ruta);
            Permisos.exigirCamino(session, fs, destino);
            int reservado = manager.inodoDelRegistro();
            if (destino.inodo() == reservado) {
                System.out.println("chgrp: " + ruta + " es un archivo reservado del sistema");
                return;
            }
            if (!actor.isRoot() && fs.consultar(destino.inodo()).duenio() != actor.getUid()) {
                System.out.println("chgrp: solo el dueno o root pueden cambiar el grupo");
                return;
            }

            // Sin -R solo se cambia la entrada indicada; con -R, ella y todo su contenido.
            List<Integer> afectados = recursivo ? fs.recorrer(destino.inodo()) : List.of(destino.inodo());
            int cambiados = 0;
            int omitidos = 0;
            for (int numero : afectados) {
                if (numero == reservado) {
                    continue;
                }
                Inode inodo = fs.consultar(numero);
                // Un usuario normal solo cambia lo que es suyo; lo de otros se salta.
                if (!actor.isRoot() && inodo.duenio() != actor.getUid()) {
                    omitidos++;
                    continue;
                }
                // Se conservan el dueno y los permisos; solo cambia el grupo.
                fs.cambiarAtributos(numero, inodo.duenio(), nuevoGrupo.getGid(), inodo.permisos());
                cambiados++;
            }
            if (!recursivo) {
                System.out.println("Grupo actualizado");
            } else {
                System.out.println("Grupo actualizado en " + cambiados + " elementos"
                        + (omitidos > 0 ? " (" + omitidos + " omitidos por no ser tuyos)" : ""));
            }
        } catch (IOException error) {
            System.out.println("chgrp: " + error.getMessage());
        }
    }
}
