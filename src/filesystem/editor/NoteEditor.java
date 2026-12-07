package filesystem.editor;

import filesystem.utils.Mensajes;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Editor de texto note. Trabaja por lineas, igual que los editores de consola clasicos como ed. El
 * texto se guarda en una lista de lineas en memoria y el archivo no se modifica hasta que el
 * usuario decide guardar al salir.
 *
 * Una consola de Java entrega lo que se escribe recien cuando se presiona Enter, asi que no puede
 * detectar Ctrl+X en el momento en que se presiona. Por eso, para salir se escribe Ctrl+X y luego
 * Enter en una linea sola, o tambien ^X o :x.
 *
 * Todo lo que no empieza con dos puntos se agrega al final del texto. Lo que empieza con dos puntos
 * es un comando del editor: :p muestra el texto con el numero de cada linea, :a agrega una linea al
 * final y sirve para lineas que empiezan con dos puntos, :i inserta una linea antes de la linea
 * indicada, :e reemplaza una linea, :d borra una linea, :h muestra la ayuda y :x sale preguntando
 * si se guardan los cambios.
 */
public class NoteEditor {
    // Caracter que envia la consola cuando se presiona Ctrl+X, que es el codigo ASCII 24.
    private static final String CTRL_X = "\u0018";

    private final List<String> lineas = new ArrayList<>();
    private boolean modificado;
    // Si el usuario puede leer el archivo pero no escribir en el, solo puede ver el texto con :p y
    // salir.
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

    // Devuelve el texto final del archivo, con las lineas unidas por saltos de linea.
    public String contenido() {
        return lineas.isEmpty() ? "" : String.join("\n", lineas) + "\n";
    }

    // Muestra el archivo y lee comandos hasta que el usuario sale. Devuelve true si hay que
    // guardar, es decir, si hubo cambios y el usuario respondio que si.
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
        // Se acabo la entrada, por ejemplo con Ctrl+D o Ctrl+Z. Como no hay a quien preguntar, no
        // se guarda nada.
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

    // Separa el comando en sus partes. Por ejemplo, :e 3 hola mundo se separa en el comando :e, el
    // numero 3 y el texto hola mundo.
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
                // Se puede insertar despues de la ultima linea, por eso el numero puede llegar
                // hasta la cantidad de lineas mas uno.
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

    // Lee el numero de linea que viene en el comando. Si falta o no esta entre 1 y el maximo, avisa
    // al usuario y devuelve 0.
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
            // Si no es un numero se avisa mas abajo, igual que cuando el numero esta fuera de
            // rango.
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
