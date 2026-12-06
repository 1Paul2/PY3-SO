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
import filesystem.users.User;
import filesystem.users.UserManager;

/**
 * chown [-R] <usuario> <ruta>: cambia el dueno de un archivo o carpeta.
 * Con -R tambien cambia el dueno de todo lo que esta dentro de la carpeta.
 * Solo root puede usarlo, igual que en Linux: si cualquiera pudiera regalar
 * archivos, podria hacer pasar como de otro algo que el creo.
 */
public class ChownCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        boolean recursivo = args.length == 3 && args[0].equals("-R");
        boolean simple = args.length == 2 && !args[0].startsWith("-");
        if (!recursivo && !simple) {
            Mensajes.aviso("Uso: chown [-R] <usuario> <ruta>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("chown: no hay un disco activo");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null || !actor.isRoot()) {
            Mensajes.error("chown: solo root puede cambiar el dueno");
            return;
        }
        String nombreUsuario = recursivo ? args[1] : args[0];
        String ruta = recursivo ? args[2] : args[1];

        try {
            UserManager manager = new UserManager(fs);
            User nuevoDuenio = manager.cargar().usuarios().stream()
                    .filter(usuario -> usuario.getNombreUsuario().equals(nombreUsuario))
                    .findFirst().orElse(null);
            if (nuevoDuenio == null) {
                Mensajes.error("chown: el usuario no existe: " + nombreUsuario);
                return;
            }

            Ubicacion destino = PathResolver.resolver(fs, session.getDirectorioActual(), ruta);
            int reservado = manager.inodoDelRegistro();
            if (destino.inodo() == reservado) {
                Mensajes.error("chown: " + ruta + " es un archivo reservado del sistema");
                return;
            }

            // Sin -R solo se cambia la entrada indicada; con -R, ella y todo su contenido.
            List<Integer> afectados = recursivo ? fs.recorrer(destino.inodo()) : List.of(destino.inodo());
            int cambiados = 0;
            for (int numero : afectados) {
                if (numero == reservado) {
                    continue;
                }
                Inode inodo = fs.consultar(numero);
                // Se conservan el grupo y los permisos; solo cambia el dueno.
                fs.cambiarAtributos(numero, nuevoDuenio.getUid(), inodo.grupo(), inodo.permisos());
                cambiados++;
            }
            Mensajes.exito(recursivo
                    ? "Propietario actualizado en " + cambiados + " elementos"
                    : "Propietario actualizado");
        } catch (IOException error) {
            Mensajes.error("chown: " + error.getMessage());
        }
    }
}
