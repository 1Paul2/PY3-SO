package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import filesystem.commands.Command;
import filesystem.terminal.Session;

public class PwdCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 0) {
            Mensajes.aviso("Uso: pwd");
            return;
        }
        if (session.getFileSystem() == null) {
            Mensajes.error("pwd: no hay un disco activo");
            return;
        }
        System.out.println(session.getDirectorioActual().rutaAbsoluta());
    }
}
