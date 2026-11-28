package filesystem.commands;

import filesystem.commands.impl.ExitCommand;
import java.util.Map;
import java.util.HashMap;

public class CommandFactory {
    private final Map<String, Command> commandos = new HashMap<>();

    public CommandFactory() {
        commandos.put("exit", new ExitCommand());
    }

    public Command getCommand(String commandName) {
        return commandos.get(commandName);
    }
}
