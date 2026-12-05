package filesystem.commands;

import filesystem.commands.impl.ExitCommand;
import filesystem.commands.impl.NewtermCommand;
import filesystem.commands.impl.ClearCommand;
import filesystem.commands.impl.FormatCommand;
import filesystem.commands.impl.CdCommand;
import filesystem.commands.impl.PwdCommand;
import filesystem.commands.impl.MkdirCommand;
import filesystem.commands.impl.LsCommand;
import filesystem.commands.impl.TouchCommand;
import filesystem.commands.impl.SuCommand;
import filesystem.commands.impl.WhoamiCommand;
import filesystem.commands.impl.GroupaddCommand;
import filesystem.commands.impl.UseraddCommand;
import filesystem.commands.impl.PasswdCommand;
import filesystem.commands.impl.ChmodCommand;
import filesystem.commands.impl.ChownCommand;
import filesystem.commands.impl.ChgrpCommand;
import filesystem.commands.impl.MvCommand;
import filesystem.commands.impl.RmCommand;
import filesystem.commands.impl.WhereisCommand;
import filesystem.commands.impl.LnCommand;
import filesystem.commands.impl.CatCommand;
import filesystem.commands.impl.LessCommand;
import filesystem.commands.impl.ViewFilesOpenCommand;
import filesystem.commands.impl.NoteCommand;
import filesystem.commands.impl.InfoFSCommand;
import filesystem.commands.impl.ViewFCBCommand;
import java.util.Map;
import java.util.HashMap;

public class CommandFactory {
    private final Map<String, Command> commandos = new HashMap<>();

    public CommandFactory() {
        commandos.put("exit", new ExitCommand());
        commandos.put("newterm", new NewtermCommand());
        commandos.put("clear", new ClearCommand());
        commandos.put("format", new FormatCommand());
        commandos.put("cd", new CdCommand());
        commandos.put("pwd", new PwdCommand());
        commandos.put("mkdir", new MkdirCommand());
        commandos.put("ls", new LsCommand());
        commandos.put("touch", new TouchCommand());
        commandos.put("su", new SuCommand());
        commandos.put("whoami", new WhoamiCommand());
        commandos.put("groupadd", new GroupaddCommand());
        commandos.put("useradd", new UseraddCommand());
        commandos.put("passwd", new PasswdCommand());
        commandos.put("chmod", new ChmodCommand());
        commandos.put("chown", new ChownCommand());
        commandos.put("chgrp", new ChgrpCommand());
        commandos.put("mv", new MvCommand());
        commandos.put("rm", new RmCommand());
        commandos.put("whereis", new WhereisCommand());
        commandos.put("ln", new LnCommand());
        commandos.put("cat", new CatCommand());
        commandos.put("less", new LessCommand());
        commandos.put("note", new NoteCommand());
        Command viewFilesOpen = new ViewFilesOpenCommand();
        commandos.put("viewFilesOpen", viewFilesOpen);
        commandos.put("viewFileOpen", viewFilesOpen);
        commandos.put("infoFS", new InfoFSCommand());
        commandos.put("viewFCB", new ViewFCBCommand());
    }

    public Command getCommand(String commandName) {
        return commandos.get(commandName);
    }
}
