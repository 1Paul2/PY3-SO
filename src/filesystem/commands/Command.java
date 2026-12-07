package filesystem.commands;

import filesystem.terminal.Session;

/**
 * Interfaz que comparten todos los comandos de la terminal. Cada comando la implementa a su manera,
 * y asi la terminal puede ejecutar cualquiera de ellos sin saber cual es.
 */
public interface Command {

    /**
     * Ejecuta el comando. Recibe la sesion de la terminal desde donde se escribio, que es donde
     * estan el usuario y la carpeta actual, y los argumentos que el usuario escribio despues del
     * nombre del comando.
     */
    void execute(Session session, String[] args);
}
