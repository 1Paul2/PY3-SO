package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.Arrays;
import filesystem.commands.Command;
import filesystem.terminal.Session;

public class SuCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length > 1) {
            Mensajes.aviso("Uso: su [usuario]");
            return;
        }
        if (session.getFileSystem() == null) {
            Mensajes.error("su: no hay un disco activo");
            return;
        }

        String nombre = args.length == 0 ? "root" : args[0];
        char[] contrasena = session.leerContrasena("Contrasena: ");
        if (contrasena == null) {
            return;
        }
        try {
            if (!session.cambiarUsuario(nombre, contrasena)) {
                Mensajes.error("su: usuario o contrasena incorrectos");
            }
        } catch (IOException error) {
            Mensajes.error("su: " + error.getMessage());
        } finally {
            Arrays.fill(contrasena, '\0');
        }
    }
}
