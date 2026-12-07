package filesystem.commands.impl;

import filesystem.commands.Command;
import filesystem.terminal.Session;
import filesystem.utils.ConsoleColors;

public class ClearCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        // Imprime el codigo especial que le indica a la consola que borre la pantalla y el
        // historial, y que lleve el cursor arriba.
        System.out.print(ConsoleColors.CLEAR_SCREEN);
        System.out.flush();
    }

}
