package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.Arrays;
import java.util.Scanner;
import filesystem.commands.Command;
import filesystem.terminal.Session;
import filesystem.users.User;
import filesystem.users.UserManager;

public class UseraddCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length < 1 || args.length > 2) {
            Mensajes.aviso("Uso: useradd <usuario> [grupo]");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null || !actor.isRoot()) {
            Mensajes.error("useradd: se requiere una sesion como root");
            return;
        }

        Scanner entrada = session.getEntrada();
        System.out.print("Nombre completo: ");
        if (!entrada.hasNextLine()) {
            return;
        }
        String nombreCompleto = entrada.nextLine().trim();
        char[] contrasena = session.leerContrasena("Contrasena: ");
        if (contrasena == null) {
            return;
        }
        char[] confirmacion = session.leerContrasena("Confirmar contrasena: ");
        try {
            if (!Arrays.equals(contrasena, confirmacion)) {
                Mensajes.error("useradd: las contrasenas no coinciden");
                return;
            }
            String grupo = args.length == 2 ? args[1] : null;
            new UserManager(session.getFileSystem()).crearUsuario(args[0], nombreCompleto, grupo, contrasena);
            Mensajes.exito("Usuario creado");
        } catch (IOException | IllegalArgumentException error) {
            Mensajes.error("useradd: " + error.getMessage());
        } finally {
            Arrays.fill(contrasena, '\0');
            if (confirmacion != null) {
                Arrays.fill(confirmacion, '\0');
            }
        }
    }
}
