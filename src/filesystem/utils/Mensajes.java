package filesystem.utils;

/**
 * Imprime los mensajes de los comandos con un color segun su tipo, para que se
 * distingan de un vistazo en la terminal:
 * - error (rojo): la operacion no se hizo, por ejemplo "Permiso denegado".
 * - exito (verde): la operacion se completo, por ejemplo "Archivo creado".
 * - aviso (amarillo): informacion para el usuario, por ejemplo como se usa un comando.
 *
 * Los colores son codigos ANSI (los mismos de ConsoleColors). Despues de cada
 * mensaje se vuelve al color normal con RESET, para no pintar lo que sigue.
 */
public final class Mensajes {
    private Mensajes() {
    }

    public static void error(String texto) {
        System.out.println(ConsoleColors.RED + texto + ConsoleColors.RESET);
    }

    public static void exito(String texto) {
        System.out.println(ConsoleColors.GREEN + texto + ConsoleColors.RESET);
    }

    public static void aviso(String texto) {
        System.out.println(ConsoleColors.YELLOW + texto + ConsoleColors.RESET);
    }
}
