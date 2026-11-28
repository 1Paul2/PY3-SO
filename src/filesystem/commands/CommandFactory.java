package filesystem.commands;

import filesystem.commands.impl.ExitCommand;
import filesystem.commands.impl.ClearCommand;
import filesystem.commands.impl.FormatCommand;
import java.util.Map;
import java.util.HashMap;

public class CommandFactory {
    private final Map<String, Command> commandos = new HashMap<>();

    public CommandFactory() {
        commandos.put("exit", new ExitCommand());
        commandos.put("clear", new ClearCommand());
        commandos.put("format", new FormatCommand());
    }

    public Command getCommand(String commandName) {
        return commandos.get(commandName);
    }
}
