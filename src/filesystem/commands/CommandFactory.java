package filesystem.commands;

import filesystem.commands.impl.ExitCommand;
import filesystem.commands.impl.ClearCommand;
import filesystem.commands.impl.FormatCommand;
import filesystem.commands.impl.CdCommand;
import filesystem.commands.impl.PwdCommand;
import filesystem.commands.impl.MkdirCommand;
import filesystem.commands.impl.LsCommand;
import filesystem.commands.impl.TouchCommand;
import filesystem.commands.impl.SuCommand;
import filesystem.commands.impl.WhoamiCommand;
import java.util.Map;
import java.util.HashMap;

public class CommandFactory {
    private final Map<String, Command> commandos = new HashMap<>();

    public CommandFactory() {
        commandos.put("exit", new ExitCommand());
        commandos.put("clear", new ClearCommand());
        commandos.put("format", new FormatCommand());
        commandos.put("cd", new CdCommand());
        commandos.put("pwd", new PwdCommand());
        commandos.put("mkdir", new MkdirCommand());
        commandos.put("ls", new LsCommand());
        commandos.put("touch", new TouchCommand());
        commandos.put("su", new SuCommand());
        commandos.put("whoami", new WhoamiCommand());
    }

    public Command getCommand(String commandName) {
        return commandos.get(commandName);
    }
}
