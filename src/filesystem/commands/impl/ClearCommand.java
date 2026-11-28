package filesystem.commands.impl;

import filesystem.commands.Command;
import filesystem.terminal.Session;
import filesystem.utils.ConsoleColors;

public class ClearCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        // Clear the terminal screen
        System.out.print(ConsoleColors.CLEAR_SCREEN);
        System.out.flush();
    }

}
