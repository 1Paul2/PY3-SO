package filesystem.commands.impl;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Convierte las fechas que se guardan en el disco, que estan en milisegundos, en un texto que se
 * puede leer con el dia, el mes, el ano y la hora.
 */
final class Fechas {
    private Fechas() {
    }

    // Devuelve la fecha con el formato dia, mes, ano y hora, por ejemplo 05/12/2026 14:00:00.
    static String texto(long milisegundos) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date(milisegundos));
    }
}
