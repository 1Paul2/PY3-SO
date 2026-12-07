package filesystem.editor;

import filesystem.utils.Mensajes;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Editor de texto 'note'. Trabaja por lineas, como los editores de consola
 * clasicos (ed): el texto se guarda en una lista de lineas en memoria y el
 * archivo no se toca hasta que el usuario decide guardar al salir.
 *
 * Una consola de Java entrega lo escrito recien al presionar Enter, asi que
 * Ctrl+X no se puede detectar en el momento. Por eso se sale escribiendo, en
 * una linea sola, Ctrl+X y Enter, ^X o :x.
 *
 * Todo lo que no empiece con ':' se agrega al final del texto. Comandos:
 *   :p - muestra el texto con el numero de cada linea
 *   :a texto - agrega una linea al final (sirve para lineas que empiezan con ':')
 *   :i n texto - inserta una linea antes de la linea n
 *   :e n texto - reemplaza la linea n
 *   :d n - borra la linea n
 *   :h - muestra esta ayuda
 *   :x, ^X, Ctrl+X - sale y pregunta si se guardan los cambios
 */
public class NoteEditor {
    // Caracter que manda la consola al presionar Ctrl+X (codigo ASCII 24).
    private static final String CTRL_X = "\u0018";

    private final List<String> lineas = new ArrayList<>();
    private boolean modificado;
    // Si el usuario puede leer pero no escribir, solo se deja ver el texto (:p) y salir.
    private final boolean soloLectura;

    public NoteEditor(String contenido) {
        this(contenido, false);
    }

    public NoteEditor(String contenido, boolean soloLectura) {
        this.soloLectura = soloLectura;
        if (!contenido.isEmpty()) {
            lineas.addAll(contenido.lines().toList());
        }
    }

    // Texto final del archivo: las lineas unidas con saltos de linea.
    public String contenido() {
        return lineas.isEmpty() ? "" : String.join("\n", lineas) + "\n";
    }

    // Muestra el archivo y lee comandos hasta que el usuario sale.
    // Devuelve true si hay que guardar: hubo cambios y el usuario respondio que si.
    public boolean editar(Scanner entrada, String nombre) {
        System.out.println("--- note: " + nombre + (soloLectura ? " [solo lectura]" : "")
                + " (:h ayuda, :x o ^X salir) ---");
        mostrar();
        while (entrada.hasNextLine()) {
            String linea = entrada.nextLine();
            if (esSalida(linea)) {
                return preguntarGuardar(entrada);
            }
            if (soloLectura && !linea.equals(":p") && !linea.equals(":h")) {
                Mensajes.error("Solo lectura: no tiene permiso para modificar este archivo");
            } else if (linea.startsWith(":")) {
                ejecutar(linea);
            } else {
                lineas.add(linea);
                modificado = true;
            }
        }
        // Se acabo la entrada (Ctrl+D / Ctrl+Z): no hay a quien preguntar, no se guarda.
        return false;
    }

    private boolean esSalida(String linea) {
        String limpia = linea.strip();
        return limpia.equals(CTRL_X) || limpia.equalsIgnoreCase("^X") || limpia.equals(":x");
    }

    private boolean preguntarGuardar(Scanner entrada) {
        if (!modificado) {
            return false;
        }
        while (true) {
            System.out.print("Guardar cambios? (s/n): ");
            if (!entrada.hasNextLine()) {
                return false;
            }
            String respuesta = entrada.nextLine().strip().toLowerCase();
            if (respuesta.equals("s")) {
                return true;
            }
            if (respuesta.equals("n")) {
                return false;
            }
        }
    }

    // Separa el comando en sus partes: ":e 3 hola mundo" -> [":e", "3", "hola mundo"].
    private void ejecutar(String linea) {
        String[] partes = linea.split(" ", 3);
        switch (partes[0]) {
            case ":p" -> mostrar();
            case ":h" -> ayuda();
            case ":a" -> {
                lineas.add(partes.length > 1 ? linea.substring(3) : "");
                modificado = true;
            }
            case ":i" -> {
                // Se puede insertar despues de la ultima linea (n = cantidad + 1).
                int numero = numeroDeLinea(partes, lineas.size() + 1);
                if (numero > 0) {
                    lineas.add(numero - 1, partes.length > 2 ? partes[2] : "");
                    modificado = true;
                }
            }
            case ":e" -> {
                int numero = numeroDeLinea(partes, lineas.size());
                if (numero > 0) {
                    lineas.set(numero - 1, partes.length > 2 ? partes[2] : "");
                    modificado = true;
                }
            }
            case ":d" -> {
                int numero = numeroDeLinea(partes, lineas.size());
                if (numero > 0) {
                    lineas.remove(numero - 1);
                    modificado = true;
                }
            }
            default -> Mensajes.error("Comando desconocido: " + partes[0] + " (:h para ver la ayuda)");
        }
    }

    // Lee el numero de linea del comando. Devuelve 0 y avisa si falta o no esta entre 1 y maximo.
    private int numeroDeLinea(String[] partes, int maximo) {
        if (partes.length < 2) {
            Mensajes.error("Falta el numero de linea");
            return 0;
        }
        try {
            int numero = Integer.parseInt(partes[1]);
            if (numero >= 1 && numero <= maximo) {
                return numero;
            }
        } catch (NumberFormatException error) {
            // Se avisa abajo, igual que un numero fuera de rango.
        }
        Mensajes.error("Linea invalida: " + partes[1]);
        return 0;
    }

    private void mostrar() {
        if (lineas.isEmpty()) {
            System.out.println("(archivo vacio)");
        }
        for (int i = 0; i < lineas.size(); i++) {
            System.out.printf("%3d| %s%n", i + 1, lineas.get(i));
        }
    }

    // Correccion - Poll: la ayuda separa cada comando de su descripcion con un guion en vez de espacios de relleno.
    private void ayuda() {
        System.out.println("Escriba texto para agregarlo al final. Comandos:");
        System.out.println("  :p - mostrar el texto con numeros de linea");
        System.out.println("  :a texto - agregar una linea al final");
        System.out.println("  :i n texto - insertar una linea antes de la linea n");
        System.out.println("  :e n texto - reemplazar la linea n");
        System.out.println("  :d n - borrar la linea n");
        System.out.println("  :x, ^X, Ctrl+X - salir (pregunta si se guarda)");
    }
}
