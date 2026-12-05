package filesystem.commands.impl;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Convierte las fechas guardadas en el disco (milisegundos) a texto legible. */
final class Fechas {
    private Fechas() {
    }

    // 1733421600000 -> "05/12/2026 14:00:00"
    static String texto(long milisegundos) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date(milisegundos));
    }
}
