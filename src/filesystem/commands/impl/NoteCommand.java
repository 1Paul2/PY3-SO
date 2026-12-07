package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Destino;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.editor.NoteEditor;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;
import filesystem.structures.TablaArchivosTerminal;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.User;

public class NoteCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            Mensajes.aviso("Uso: note <archivo>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("note: no hay un disco activo");
            return;
        }
        User usuario = session.getUsuarioActual();
        if (usuario == null) {
            Mensajes.error("note: se requiere una sesion de usuario activa");
            return;
        }
        String ruta = args[0];
        if (ruta.endsWith("/")) {
            Mensajes.error("note: la ruta de un archivo no puede terminar en /");
            return;
        }

        TablaArchivosTerminal.Abierto apertura = null;
        try {
            Destino destino;
            int numero;
            String contenido;
            boolean soloLectura;
            synchronized (fs) {
                destino = PathResolver.resolverDestino(fs, session.getDirectorioActual(), ruta, session);
                Permisos.exigirCamino(session, fs, destino.padre());
                DirectoryEntry entrada = fs.leerDirectorio(destino.padre().inodo()).buscar(destino.nombre());
                if (entrada == null) {
                    // Si el archivo no existe, se crea al guardar, igual que en el editor nano.
                    // Para crear algo dentro de una carpeta hay que tener permiso de escritura y
                    // permiso para entrar en ella.
                    Permisos.exigir(session, fs.consultar(destino.padre().inodo()),
                            Permisos.ESCRIBIR | Permisos.EJECUTAR);
                    numero = -1;
                    contenido = "";
                    soloLectura = false;
                } else {
                    Permisos.exigir(session, fs.consultar(destino.padre().inodo()), Permisos.EJECUTAR);
                    Inode inodo = fs.consultar(entrada.inodo());
                    // Para abrir el archivo basta con poder leerlo. Si ademas se puede escribir en
                    // el, se abre para editar, y si no, se abre en modo de solo lectura.
                    Permisos.exigir(session, inodo, Permisos.LEER);
                    soloLectura = !Permisos.tiene(session, inodo, Permisos.ESCRIBIR);
                    numero = inodo.numero();
                    // Mientras se edita, el archivo queda registrado en la tabla de archivos
                    // abiertos.
                    apertura = session.abrirArchivo(new Ubicacion(numero, destino.nombre(), destino.padre()));
                    contenido = new String(fs.leer(numero), StandardCharsets.UTF_8);
                }
            }

            // La edicion se hace fuera del bloque synchronized. Asi, mientras el usuario escribe,
            // las demas terminales pueden seguir usando el disco.
            NoteEditor editor = new NoteEditor(contenido, soloLectura);
            if (!editor.editar(session.getEntrada(), ruta)) {
                Mensajes.aviso(soloLectura ? "Archivo cerrado" : "No se guardaron cambios");
                return;
            }
            byte[] datos = editor.contenido().getBytes(StandardCharsets.UTF_8);
            if (numero >= 0) {
                fs.escribir(numero, datos);
            } else {
                crearConContenido(fs, usuario, destino, datos);
            }
            Mensajes.exito("Cambios guardados");
        } catch (IOException error) {
            Mensajes.error("note: " + ruta + ": " + error.getMessage());
        } finally {
            if (apertura != null) {
                apertura.close();
            }
        }
    }

    // Crea el archivo nuevo a nombre del usuario, con permisos 64 igual que touch, y le escribe el
    // texto. Si el texto no cabe en el disco, se borra el archivo recien creado para no dejarlo
    // vacio.
    private void crearConContenido(FileSystem fs, User usuario, Destino destino, byte[] datos) throws IOException {
        int padre = destino.padre().inodo();
        synchronized (fs) {
            fs.crearEntrada(padre, destino.nombre(), Inode.Tipo.ARCHIVO, usuario.getUid(), usuario.getGid(), 064);
            int numero = fs.leerDirectorio(padre).buscar(destino.nombre()).inodo();
            try {
                fs.escribir(numero, datos);
            } catch (IOException error) {
                try {
                    fs.borrarEntrada(padre, destino.nombre());
                } catch (IOException limpieza) {
                    error.addSuppressed(limpieza);
                }
                throw error;
            }
        }
    }
}
