package filesystem;

import filesystem.terminal.Session;
import filesystem.terminal.Terminal;

public class Main {
    public static void main(String[] args) {
        Session session = new Session();
        Terminal terminal = new Terminal(session);
        System.out.println("Bienvenido al sistema de archivos.");
        terminal.iniciar();
        System.out.println("Sistema de archivos cerrado.");

    }

}