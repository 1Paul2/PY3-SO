package filesystem.terminal;

import filesystem.users.User;
import filesystem.utils.ConsoleColors;

public class Prompt {
    // usuario@miFS en verde; si es root (administrador) en rojo, como en Linux,
    // para que se note cuando se esta trabajando con todos los permisos.
    public String mostrar(Session session) {
        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            return ">> ";
        }
        String color = usuario.isRoot() ? ConsoleColors.RED : ConsoleColors.GREEN;
        return ConsoleColors.BOLD + color + usuario.getNombreUsuario() + "@"
                + session.getDisk().getSuperBlock().getNombreFS() + ConsoleColors.RESET + ": ";
    }
}
