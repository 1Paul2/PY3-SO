package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.User;
import filesystem.users.UserManager;

/**
 * chmod <permisos> <ruta>: cambia los permisos de un archivo o carpeta.
 * Los permisos son dos digitos, el primero para el dueno y el segundo para el
 * grupo, cada uno la suma de 4 (leer), 2 (escribir) y 1 (ejecutar).
 * Ejemplo: chmod 75 archivo. Solo puede hacerlo el dueno o root.
 */
public class ChmodCommand implements Command {
    // Correccion - Poll: quito los espacios de mas en el mensaje de uso.
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 2) {
            Mensajes.aviso("Uso: chmod <permisos> <ruta> (ejemplo: chmod 75 archivo)");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("chmod: no hay un disco activo");
            return;
        }
        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            Mensajes.error("chmod: no hay una sesion de usuario activa");
            return;
        }
        // Exactamente dos digitos del 0 al 7; parseInt con base 8 los lee como octal (75 -> 075).
        if (!args[0].matches("[0-7]{2}")) {
            Mensajes.error("chmod: los permisos deben ser dos digitos del 0 al 7 (ejemplo: 75)");
            return;
        }
        int permisos = Integer.parseInt(args[0], 8);

        try {
            Ubicacion destino = PathResolver.resolver(fs, session.getDirectorioActual(), args[1]);
            Permisos.exigirCamino(session, fs, destino);
            if (destino.inodo() == new UserManager(fs).inodoDelRegistro()) {
                Mensajes.error("chmod: " + args[1] + " es un archivo reservado del sistema");
                return;
            }
            Inode inodo = fs.consultar(destino.inodo());
            if (!usuario.isRoot() && inodo.duenio() != usuario.getUid()) {
                Mensajes.error("chmod: solo el dueno o root pueden cambiar los permisos");
                return;
            }
            // Se conservan el dueno y el grupo; solo cambian los permisos.
            fs.cambiarAtributos(destino.inodo(), inodo.duenio(), inodo.grupo(), permisos);
            Mensajes.exito("Permisos actualizados");
        } catch (IOException error) {
            Mensajes.error("chmod: " + error.getMessage());
        }
    }
}
