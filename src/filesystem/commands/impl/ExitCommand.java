package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import filesystem.commands.Command;
import filesystem.terminal.GestorTerminales;
import filesystem.terminal.Session;
import java.io.IOException;

public class ExitCommand implements Command {

    @Override
    public void execute(Session session, String[] args) {
        // Una terminal adicional solo se cierra a si misma: el disco lo siguen usando las demas.
        if (!session.isPrincipal()) {
            System.out.println("Saliendo de la terminal...");
            session.detener();
            return;
        }
        // La terminal principal cierra el disco: antes desconecta las demas terminales.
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
