package filesystem.terminal;

import filesystem.utils.Mensajes;
import java.util.Scanner;
import java.util.Arrays;
import filesystem.commands.Command;
import filesystem.commands.CommandFactory;


public class Terminal {
    private Session session;
    private CommandFactory factory;
    private Scanner scanner;
    private final Prompt prompt = new Prompt();

    public Terminal(Session session) {
        this.session = session;
        this.factory = new CommandFactory();
        // Usa el lector de la sesion, el mismo que usan los comandos que piden datos.
        this.scanner = session.getEntrada();
    }

    public void iniciar() {
        while (session.isActiva()) {
            System.out.print(prompt.mostrar(session));

            if (!scanner.hasNextLine()) {
                break; // Salir si no hay más líneas de entrada
            }

            String input = scanner.nextLine();

            if (input.trim().isEmpty()) {
                continue; // Ignorar líneas vacías
            }

            String[] parts = input.trim().split("\\s+");
            String commandName = parts[0];
            String[] args = Arrays.copyOfRange(parts, 1, parts.length);

            Command command = factory.getCommand(commandName);
            if (command != null) {
                command.execute(session, args);
            } else {
                Mensajes.error("Comando no reconocido: " + commandName);
            }
        }
    }
}
