package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.Arrays;
import filesystem.commands.Command;
import filesystem.terminal.Session;
import filesystem.users.User;
import filesystem.users.UserManager;

public class PasswdCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length > 1) {
            Mensajes.aviso("Uso: passwd [usuario]");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null) {
            Mensajes.error("passwd: no hay una sesion de usuario activa");
            return;
        }

        String nombre = args.length == 0 ? actor.getNombreUsuario() : args[0];
        boolean esPropia = actor.getNombreUsuario().equals(nombre);
        if (!esPropia && !actor.isRoot()) {
            Mensajes.error("passwd: solo root puede cambiar la contrasena de otro usuario");
            return;
        }

        char[] actual = null;
        char[] nueva = null;
        char[] confirmacion = null;
        try {
            if (esPropia) {
                actual = session.leerContrasena("Contrasena actual: ");
                if (actual == null) {
                    return;
                }
            }
            nueva = session.leerContrasena("Contrasena nueva: ");
            if (nueva == null) {
                return;
            }
            confirmacion = session.leerContrasena("Confirmar contrasena nueva: ");
            if (confirmacion == null) {
                return;
            }
            if (!Arrays.equals(nueva, confirmacion)) {
                Mensajes.error("passwd: las contrasenas no coinciden");
                return;
            }
            new UserManager(session.getFileSystem()).cambiarContrasena(actor, nombre, actual, nueva);
            Mensajes.exito("Contrasena actualizada");
        } catch (IOException error) {
            Mensajes.error("passwd: " + error.getMessage());
        } finally {
            limpiar(actual);
            limpiar(nueva);
            limpiar(confirmacion);
        }
    }

    private void limpiar(char[] contrasena) {
        if (contrasena != null) {
            Arrays.fill(contrasena, '\0');
        }
    }
}
