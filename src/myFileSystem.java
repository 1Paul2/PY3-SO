import filesystem.Main;

/**
 * Punto de entrada del programa. Se puede ejecutar de dos formas. Con java myFileSystem se abre la
 * terminal sin disco, para poder usar format. Con java myFileSystem miDiscoDuro.fs se abre un disco
 * que ya existe y se pide iniciar sesion.
 *
 * Esta clase esta en el paquete por defecto para que se pueda ejecutar solo con su nombre. Todo el
 * trabajo lo hace filesystem.Main.
 */
public class myFileSystem {
    public static void main(String[] args) {
        Main.main(args);
    }
}
