package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import filesystem.commands.Command;
import filesystem.terminal.Session;
import filesystem.users.User;

public class WhoamiCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 0) {
            Mensajes.aviso("Uso: whoami");
            return;
        }

        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            Mensajes.error("whoami: no hay una sesion de usuario activa");
            return;
        }
        System.out.println("username: " + usuario.getNombreUsuario());
        System.out.println("Full name: " + usuario.getNombreCompleto());
    }
}
