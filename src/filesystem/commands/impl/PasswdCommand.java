package filesystem.commands.impl;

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
            System.out.println("Uso: passwd [usuario]");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null) {
            System.out.println("passwd: no hay una sesion de usuario activa");
            return;
        }

        String nombre = args.length == 0 ? actor.getNombreUsuario() : args[0];
        boolean esPropia = actor.getNombreUsuario().equals(nombre);
        if (!esPropia && !actor.isRoot()) {
            System.out.println("passwd: solo root puede cambiar la contrasena de otro usuario");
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
                System.out.println("passwd: las contrasenas no coinciden");
                return;
            }
            new UserManager(session.getFileSystem()).cambiarContrasena(actor, nombre, actual, nueva);
            System.out.println("Contrasena actualizada");
        } catch (IOException error) {
            System.out.println("passwd: " + error.getMessage());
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
