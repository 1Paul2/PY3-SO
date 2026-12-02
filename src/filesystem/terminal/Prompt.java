package filesystem.terminal;

import filesystem.users.User;

public class Prompt {
    public String mostrar(Session session) {
        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            return ">> ";
        }
        return usuario.getNombreUsuario() + "@" + session.getDisk().getSuperBlock().getNombreFS() + ": ";
    }
}
