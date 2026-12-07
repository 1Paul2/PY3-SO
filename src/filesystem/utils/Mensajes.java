package filesystem.utils;

/**
 * Imprime los mensajes de los comandos con un color segun su tipo, para que se distingan facilmente
 * en la terminal. Los errores salen en rojo e indican que la operacion no se hizo, por ejemplo
 * Permiso denegado. Los mensajes de exito salen en verde e indican que la operacion se completo,
 * por ejemplo Archivo creado. Los avisos salen en amarillo y dan informacion al usuario, por
 * ejemplo como se usa un comando.
 *
 * Los colores son codigos ANSI, los mismos de ConsoleColors. Despues de cada mensaje se vuelve al
 * color normal con RESET, para no pintar lo que viene despues.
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
