package filesystem.terminal;

import java.io.IOException;
import java.io.Console;
import java.util.Scanner;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.disk.Disk;

/**
 * Estado de una terminal: usuario actual y directorio actual. Cada terminal
 * tiene la suya y todas comparten el mismo FileSystem.
 */
public class Session {
    private Disk disk;
    private FileSystem fileSystem;
    private Ubicacion directorioActual = PathResolver.RAIZ;
    private boolean activa = true;

    // Lector del teclado de esta terminal. Es uno solo y lo comparten la
    // terminal y los comandos que piden datos (como format): si cada uno
    // creara su propio Scanner, uno podria quedarse con lo que escribio el
    // usuario para el otro.
    private final Console consola = System.console();
    private final Scanner entrada = consola == null ? new Scanner(System.in) : new Scanner(consola.reader());

    public char[] leerContrasena(String mensaje) {
        if (consola != null) {
            return consola.readPassword("%s", mensaje);
        }
        System.out.print(mensaje);
        return entrada.hasNextLine() ? entrada.nextLine().toCharArray() : null;
    }

    public Scanner getEntrada() {
        return entrada;
    }

    public Disk getDisk() {
        return disk;
    }

    public FileSystem getFileSystem() {
        return fileSystem;
    }

    public Ubicacion getDirectorioActual() {
        return directorioActual;
    }

    public void setDirectorioActual(Ubicacion ubicacion) {
        directorioActual = ubicacion;
    }

    public void montar(Disk nuevo) throws IOException {
        try {
            FileSystem sistema = new FileSystem(nuevo);
            sistema.inicializarRaiz();
            disk = nuevo;
            fileSystem = sistema;
            directorioActual = PathResolver.RAIZ;
        } catch (IOException | RuntimeException error) {
            try {
                nuevo.close();
            } catch (IOException cierre) {
                error.addSuppressed(cierre);
            }
            throw error;
        }
    }

    public void cerrarDisco() throws IOException {
        if (disk != null) {
            disk.close();
            disk = null;
            fileSystem = null;
            directorioActual = PathResolver.RAIZ;
        }
    }

    public boolean isActiva() {
        return activa;
    }

    public void detener() {
        activa = false;
    }

}
