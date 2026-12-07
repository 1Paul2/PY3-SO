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
        // Usa el mismo lector de teclado de la sesion, que tambien usan los comandos que piden
        // datos.
        this.scanner = session.getEntrada();
    }

    public void iniciar() {
        while (session.isActiva()) {
            System.out.print(prompt.mostrar(session));

            if (!scanner.hasNextLine()) {
                break; // ya no hay nada mas que leer, asi que termina el ciclo
            }

            String input = scanner.nextLine();

            if (input.trim().isEmpty()) {
                continue; // si la linea esta vacia, vuelve a mostrar el prompt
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
