package filesystem.terminal;

import filesystem.users.User;
import filesystem.utils.ConsoleColors;

public class Prompt {
    // Muestra el usuario y el nombre del sistema de archivos. Si el usuario es root, que es el
    // administrador, se pinta de rojo como en Linux, para que se note que se esta trabajando con
    // todos los permisos. Los demas usuarios se pintan de verde.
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
