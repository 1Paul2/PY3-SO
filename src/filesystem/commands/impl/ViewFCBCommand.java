package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.Arrays;
import java.util.stream.Collectors;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.disk.SuperBlock;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Group;
import filesystem.users.Permisos;
import filesystem.users.User;
import filesystem.users.UserManager;

/**
 * Comando viewFCB, que muestra el bloque de control de archivo, conocido como FCB, de un archivo o
 * de una carpeta. En este sistema el FCB es el i-nodo, que guarda el dueno, el grupo, los permisos,
 * las fechas, el tamano y los punteros a los bloques de datos, que es lo que se conoce como
 * asignacion indexada. El nombre no se guarda en el i-nodo, sino en la entrada de la carpeta que
 * apunta a el.
 */
public class ViewFCBCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            Mensajes.aviso("Uso: viewFCB <archivo>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("viewFCB: no hay un disco activo");
            return;
        }
        if (session.getUsuarioActual() == null) {
            Mensajes.error("viewFCB: se requiere una sesion de usuario activa");
            return;
        }

        try {
            synchronized (fs) {
                Ubicacion ubicacion = PathResolver.resolver(fs, session.getDirectorioActual(), args[0], session);
                // Igual que el comando stat de Linux, basta con poder llegar hasta el archivo, sin
                // necesidad de tener permiso para leerlo.
                Permisos.exigirCamino(session, fs, ubicacion);
                mostrar(session, fs, ubicacion, fs.consultar(ubicacion.inodo()));
            }
        } catch (IOException error) {
            Mensajes.error("viewFCB: " + args[0] + ": " + error.getMessage());
        }
    }

    private void mostrar(Session session, FileSystem fs, Ubicacion ubicacion, Inode inodo) throws IOException {
        UserManager.Registro registro = new UserManager(fs).cargar();
        String duenio = String.valueOf(inodo.duenio());
        for (User usuario : registro.usuarios()) {
            if (usuario.getUid() == inodo.duenio()) {
                duenio = usuario.getNombreUsuario() + " (uid " + inodo.duenio() + ")";
            }
        }
        String grupo = String.valueOf(inodo.grupo());
        for (Group g : registro.grupos()) {
            if (g.getGid() == inodo.grupo()) {
                grupo = g.getNombre() + " (gid " + inodo.grupo() + ")";
            }
        }

        boolean esArchivo = inodo.tipo() == Inode.Tipo.ARCHIVO;
        String nombre = ubicacion.padre() == null ? "/" : ubicacion.nombre();
        System.out.println("Nombre: " + nombre);
        System.out.println("Ruta: " + ubicacion.rutaAbsoluta());
        System.out.println("Tipo: " + (esArchivo ? "Archivo" : "Directorio"));
        System.out.println("Dueno: " + duenio);
        System.out.println("Grupo: " + grupo);
        System.out.println("Permisos: " + String.format("%02o", inodo.permisos())
                + " (" + Permisos.texto(inodo.permisos()) + ")");
        System.out.println("Fecha de creacion: " + Fechas.texto(inodo.creado()));
        System.out.println("Modificado: " + Fechas.texto(inodo.modificado()));
        System.out.println("Tamano: " + inodo.tamanio() + " bytes");
        System.out.println("Enlaces: " + inodo.enlaces());
        if (esArchivo) {
            int veces = fs.vecesAbierto(inodo.numero());
            System.out.println("Estado: " + (veces == 0 ? "Cerrado" : "Abierto (" + veces + " veces)"));
        }
        mostrarUbicacion(session, fs, inodo);
    }

    // Muestra donde esta guardado el archivo en el disco: en que bloque de la tabla de i-nodos esta
    // su i-nodo y en que bloques de datos esta su contenido.
    private void mostrarUbicacion(Session session, FileSystem fs, Inode inodo) throws IOException {
        SuperBlock sb = session.getDisk().getSuperBlock();
        int porBloque = sb.getTamanioBloque() / SuperBlock.TAMANIO_INODO;
        int bloqueInodo = sb.getInicioTablaInodos() + inodo.numero() / porBloque;
        System.out.println("I-nodo: " + inodo.numero() + " (bloque " + bloqueInodo
                + " de la tabla de i-nodos)");

        int[] directos = inodo.directos();
        int usados = 0;
        while (usados < directos.length && directos[usados] != 0) {
            usados++;
        }
        System.out.println("Punteros directos: " + (usados == 0 ? "ninguno" : lista(Arrays.copyOf(directos, usados))));
        System.out.println("Bloque indirecto: " + (inodo.indirecto() == 0 ? "ninguno" : inodo.indirecto()));
        int[] datos = fs.bloquesDeDatos(inodo.numero());
        System.out.println("Bloques de datos: " + (datos.length == 0 ? "ninguno" : datos.length + " (" + lista(datos) + ")"));
    }

    private String lista(int[] bloques) {
        return Arrays.stream(bloques).mapToObj(String::valueOf).collect(Collectors.joining(", "));
    }
}
