package filesystem.terminal;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.io.Console;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Scanner;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.disk.Disk;
import filesystem.structures.OpenFileTable;
import filesystem.structures.TablaArchivosTerminal;
import filesystem.users.Group;
import filesystem.users.User;
import filesystem.users.UserManager;

/**
 * Estado de una terminal: el usuario que inicio sesion y la carpeta en la que esta. Cada terminal
 * tiene su propia sesion y todas comparten el mismo sistema de archivos.
 */
public class Session {
    // Cantidad de oportunidades que tiene el usuario para escribir bien su nombre y su contrasena.
    private static final int INTENTOS_LOGIN = 3;

    private Disk disk;
    private FileSystem fileSystem;
    private User usuarioActual;
    private Ubicacion directorioActual = PathResolver.RAIZ;
    private boolean activa = true;
    // Archivos que abrio esta terminal. Es el primer nivel de la tabla de archivos abiertos.
    private final TablaArchivosTerminal archivosAbiertos = new TablaArchivosTerminal();

    // Lector del teclado de esta terminal. Hay uno solo y lo comparten la terminal y los comandos
    // que piden datos, como format. Si cada uno creara su propio Scanner, uno de ellos podria
    // quedarse con lo que el usuario escribio para el otro.
    private final Console consola;
    private final Scanner entrada;
    // La terminal principal es la que se abrio al ejecutar el programa. Es la unica que puede
    // formatear y es la que cierra el disco al salir.
    private final boolean principal;

    // Constructor de la terminal principal. Lee del teclado de la consola donde se ejecuto el
    // programa.
    public Session() {
        consola = System.console();
        if (consola == null) {
            entrada = new Scanner(System.in); // si no hay consola, lee de la entrada estandar
        } else {
            entrada = new Scanner(consola.reader()); // si hay consola, lee directamente de ella
        }
        principal = true;
    }

    // Constructor de una terminal adicional. Usa el mismo disco y el mismo sistema de archivos que
    // la principal, pero tiene su propio teclado, su propio usuario, su propia carpeta actual y su
    // propia tabla de archivos abiertos. Empieza sin usuario, asi que hay que iniciar sesion.
    public Session(Session origen, InputStream teclado) {
        consola = null;
        entrada = new Scanner(teclado, StandardCharsets.UTF_8);
        principal = false;
        disk = origen.disk;
        fileSystem = origen.fileSystem;
    }

    public boolean isPrincipal() {
        return principal;
    }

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

    // Abre un archivo desde esta terminal. Lo registra en la tabla general del sistema y en la
    // tabla propia de la terminal, y al cerrarlo se quita de las dos.
    public TablaArchivosTerminal.Abierto abrirArchivo(Ubicacion ubicacion) throws IOException {
        OpenFileTable.Apertura general = fileSystem.abrirArchivo(ubicacion.inodo());
        return archivosAbiertos.abrir(general, ubicacion.inodo(), ubicacion.rutaAbsoluta());
    }

    public TablaArchivosTerminal getArchivosAbiertos() {
        return archivosAbiertos;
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

    public User getUsuarioActual() {
        return usuarioActual;
    }

    // Dice si el usuario actual pertenece a un grupo, ya sea porque es su grupo principal o porque
    // aparece en la lista de miembros de ese grupo, como pasa con el grupo users.
    public boolean perteneceAGrupo(int gid) throws IOException {
        if (usuarioActual == null) {
            return false;
        }
        if (usuarioActual.getGid() == gid) {
            return true;
        }
        for (Group grupo : new UserManager(fileSystem).cargar().grupos()) {
            if (grupo.getGid() == gid) {
                return grupo.esMiembro(usuarioActual.getNombreUsuario());
            }
        }
        return false;
    }

    public boolean cambiarUsuario(String nombre, char[] contrasena) throws IOException {
        User usuario = new UserManager(fileSystem).autenticar(nombre, contrasena);
        if (usuario == null) {
            return false;
        }
        Ubicacion home = PathResolver.resolver(fileSystem, PathResolver.RAIZ, usuario.getHome());
        PathResolver.exigirDirectorio(fileSystem, home);
        usuarioActual = usuario;
        directorioActual = home;
        return true;
    }

    // Pide usuario y contrasena hasta tres veces. Devuelve true si alguien logro iniciar sesion, y
    // en ese caso la sesion queda en la carpeta personal del usuario. Devuelve false si se acabaron
    // los intentos o si ya no hay nada mas que leer, por ejemplo porque se presiono Ctrl+Z. La usan
    // Main al abrir un disco que ya existe y cada terminal nueva que se abre sobre el disco.
    public boolean iniciarSesion() throws IOException {
        for (int intento = 1; intento <= INTENTOS_LOGIN; intento++) {
            System.out.print("Usuario: ");
            if (!entrada.hasNextLine()) {
                return false;
            }
            String nombre = entrada.nextLine().trim();

            char[] contrasena = leerContrasena("Contrasena: ");
            if (contrasena == null) {
                return false;
            }
            try {
                // cambiarUsuario compara la contrasena con el hash guardado en el disco.
                if (cambiarUsuario(nombre, contrasena)) {
                    return true;
                }
            } finally {
                // Borra la contrasena de la memoria apenas se termina de usar.
                Arrays.fill(contrasena, '\0');
            }
            Mensajes.error("Usuario o contrasena incorrectos. Intentos restantes: " + (INTENTOS_LOGIN - intento));
        }
        return false;
    }

    public void montar(Disk nuevo) throws IOException {
        try {
            FileSystem sistema = new FileSystem(nuevo);
            sistema.inicializarRaiz();
            disk = nuevo;
            fileSystem = sistema;
            usuarioActual = null;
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
            usuarioActual = null;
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
