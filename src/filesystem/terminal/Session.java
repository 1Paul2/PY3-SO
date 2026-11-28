package filesystem.terminal;

import java.util.Scanner;

import filesystem.disk.Disk;

/**
 * Estado de una terminal: usuario actual y directorio actual. Cada terminal
 * tiene la suya y todas comparten el mismo FileSystem.
 */
public class Session {
    private Disk disk;
    private boolean activa = true;

    // Lector del teclado de esta terminal. Es uno solo y lo comparten la
    // terminal y los comandos que piden datos (como format): si cada uno
    // creara su propio Scanner, uno podria quedarse con lo que escribio el
    // usuario para el otro.
    private final Scanner entrada = new Scanner(System.in);

    public Scanner getEntrada() {
        return entrada;
    }

    public Disk getDisk() {
        return disk;
    }

    public void setDisk(Disk disk) {
        this.disk = disk;
    }

    public boolean isActiva() {
        return activa;
    }

    public void detener() {
        activa = false;
    }

}
