package filesystem.commands.impl;

import java.io.IOException;
import filesystem.commands.Command;
import filesystem.terminal.Session;
import filesystem.users.User;
import filesystem.users.UserManager;

public class GroupaddCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            System.out.println("Uso: groupadd <grupo>");
            return;
        }
        User actor = session.getUsuarioActual();
        if (actor == null || !actor.isRoot()) {
            System.out.println("groupadd: se requiere una sesion como root");
            return;
        }
        try {
            new UserManager(session.getFileSystem()).crearGrupo(args[0]);
            System.out.println("Grupo creado");
        } catch (IOException | IllegalArgumentException error) {
            System.out.println("groupadd: " + error.getMessage());
        }
    }
}
