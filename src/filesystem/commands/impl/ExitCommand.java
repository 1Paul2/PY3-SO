package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import filesystem.commands.Command;
import filesystem.terminal.GestorTerminales;
import filesystem.terminal.Session;
import java.io.IOException;

public class ExitCommand implements Command {

    @Override
    public void execute(Session session, String[] args) {
        // Si esta es una terminal adicional, solo se cierra ella misma, porque las demas terminales
        // siguen usando el disco.
        if (!session.isPrincipal()) {
            System.out.println("Saliendo de la terminal...");
            session.detener();
            return;
        }
        // Si es la terminal principal, primero desconecta las demas terminales y despues cierra el
        // disco.
        GestorTerminales.get().cerrarTodas();
        if (session.getDisk() != null) {
            try {
                session.cerrarDisco();
                Mensajes.exito("Disco cerrado correctamente.");
            } catch (IOException e) {
                Mensajes.error("Error al cerrar el disco: " + e.getMessage());
            }
        } else {
            Mensajes.aviso("No hay un disco activo para cerrar.");
        }
        System.out.println("Saliendo del sistema de archivos...");
        session.detener();
    }
}
