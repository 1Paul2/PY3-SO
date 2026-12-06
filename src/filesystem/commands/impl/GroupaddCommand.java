package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.commands.Command;
import filesystem.terminal.Session;
import filesystem.users.User;
import filesystem.users.UserManager;

public class GroupaddCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            Mensajes.aviso("Uso: groupadd <grupo>");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null || !actor.isRoot()) {
            Mensajes.error("groupadd: se requiere una sesion como root");
            return;
        }
        try {
            new UserManager(session.getFileSystem()).crearGrupo(args[0]);
            Mensajes.exito("Grupo creado");
        } catch (IOException | IllegalArgumentException error) {
            Mensajes.error("groupadd: " + error.getMessage());
        }
    }
}
