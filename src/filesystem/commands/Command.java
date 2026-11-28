package filesystem.commands;

import filesystem.terminal.Session;

/**
 * Interfaz comun de todos los comandos de la terminal.
 */
public interface Command {

    /**
     * Ejecuta el comando.
     *
     * @param session terminal que lo ejecuta (usuario y directorio actual)
     * @param args    argumentos escritos despues del nombre del comando
     */
    void execute(Session session, String[] args);
}
