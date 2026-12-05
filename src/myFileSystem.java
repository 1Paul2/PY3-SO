import filesystem.Main;

/**
 * Punto de entrada con el nombre que pide el enunciado. Se ejecuta de dos formas:
 *   java myFileSystem                  abre la terminal sin disco (para usar format)
 *   java myFileSystem miDiscoDuro.fs   abre un disco existente y pide iniciar sesion
 *
 * Esta en el paquete por defecto para que se pueda llamar solo con su nombre;
 * todo el trabajo lo hace filesystem.Main.
 */
public class myFileSystem {
    public static void main(String[] args) {
        Main.main(args);
    }
}
