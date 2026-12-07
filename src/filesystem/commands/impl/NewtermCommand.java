package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import filesystem.commands.Command;
import filesystem.terminal.GestorTerminales;
import filesystem.terminal.Session;

/**
 * Comando newterm, que abre otra terminal sobre el mismo disco en una ventana nueva. Cada terminal
 * tiene su propio usuario y su propia carpeta actual, es decir, su propio ambiente, y todas
 * trabajan sobre el mismo sistema de archivos al mismo tiempo.
 */
public class NewtermCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 0) {
            Mensajes.aviso("Uso: newterm");
            return;
        }
        if (session.getFileSystem() == null) {
            Mensajes.error("newterm: no hay un disco activo (use format o abra un disco)");
            return;
        }
        try {
            GestorTerminales.get().abrirTerminal(session);
        } catch (IOException error) {
            Mensajes.error("newterm: " + error.getMessage());
        }
    }
}
