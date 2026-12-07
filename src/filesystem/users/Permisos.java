package filesystem.users;

import java.io.IOException;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.Inode;
import filesystem.terminal.Session;

/**
 * Regla de proteccion de archivos. Cada archivo tiene un dueno, un grupo y dos digitos de permisos,
 * uno para el dueno y otro para el grupo. Cada digito es la suma de 4 para leer, 2 para escribir y
 * 1 para ejecutar. En una carpeta, ejecutar significa poder entrar en ella.
 *
 * Los permisos se guardan en octal. En 075, el 7 es del dueno y el 5 del grupo. Como cada digito
 * octal ocupa 3 bits, el digito del dueno se obtiene corriendo los bits 3 posiciones a la derecha,
 * y el del grupo quedandose con los ultimos 3 bits.
 */
public final class Permisos {
    public static final int LEER = 4;
    public static final int ESCRIBIR = 2;
    public static final int EJECUTAR = 1;

    private Permisos() {
    }

    public static int digitoDuenio(int permisos) {
        return (permisos >> 3) & 7;
    }

    public static int digitoGrupo(int permisos) {
        return permisos & 7;
    }

    // Dice si el usuario de la sesion tiene el permiso pedido sobre el i-nodo. Se pueden pedir
    // varios permisos a la vez combinandolos, y en ese caso hacen falta todos. Root siempre tiene
    // permiso. Si el usuario es el dueno, se usa el digito del dueno. Si no lo es pero pertenece al
    // grupo del archivo, se usa el digito del grupo. Si no es ninguna de las dos cosas, no tiene
    // ningun permiso.
    public static boolean tiene(Session session, Inode inodo, int permiso) throws IOException {
        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            return false;
        }
        if (usuario.isRoot()) {
            return true;
        }
        int digito;
        if (inodo.duenio() == usuario.getUid()) {
            digito = digitoDuenio(inodo.permisos());
        } else if (session.perteneceAGrupo(inodo.grupo())) {
            digito = digitoGrupo(inodo.permisos());
        } else {
            digito = 0;
        }
        return (digito & permiso) == permiso;
    }

    // Convierte los permisos en texto como lo muestra Linux, por ejemplo 075 se muestra como
    // rwxr-x. Las tres primeras letras son del dueno y las tres siguientes del grupo.
    public static String texto(int permisos) {
        return letras(digitoDuenio(permisos)) + letras(digitoGrupo(permisos));
    }

    private static String letras(int digito) {
        return ((digito & LEER) != 0 ? "r" : "-")
                + ((digito & ESCRIBIR) != 0 ? "w" : "-")
                + ((digito & EJECUTAR) != 0 ? "x" : "-");
    }

    // Revisa que el usuario pueda entrar a cada carpeta del camino hasta la ubicacion, sin contar
    // la ubicacion misma. Por ejemplo, para llegar a /user/ana/docs hay que poder pasar por /, por
    // /user y por /user/ana, aunque docs tenga permisos abiertos.
    public static void exigirCamino(Session session, FileSystem fs, Ubicacion ubicacion) throws IOException {
        for (Ubicacion carpeta = ubicacion.padre(); carpeta != null; carpeta = carpeta.padre()) {
            exigir(session, fs.consultar(carpeta.inodo()), EJECUTAR);
        }
    }

    // Hace lo mismo que tiene, pero si no hay permiso lanza un error para que el comando lo
    // muestre.
    public static void exigir(Session session, Inode inodo, int permiso) throws IOException {
        if (!tiene(session, inodo, permiso)) {
            throw new IOException("Permiso denegado");
        }
    }
}
