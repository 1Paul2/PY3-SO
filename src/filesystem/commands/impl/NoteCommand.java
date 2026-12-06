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
                    // El archivo no existe: se va a crear al guardar, como en nano.
                    // Crear dentro de una carpeta requiere escribir en ella (2) y entrar a ella (1).
                    Permisos.exigir(session, fs.consultar(destino.padre().inodo()),
                            Permisos.ESCRIBIR | Permisos.EJECUTAR);
                    numero = -1;
                    contenido = "";
                    soloLectura = false;
                } else {
                    Permisos.exigir(session, fs.consultar(destino.padre().inodo()), Permisos.EJECUTAR);
                    Inode inodo = fs.consultar(entrada.inodo());
                    // Para abrirlo basta con poder leer (4). Si ademas puede escribir (2),
                    // lo edita; si no, lo ve en modo de solo lectura.
                    Permisos.exigir(session, inodo, Permisos.LEER);
                    soloLectura = !Permisos.tiene(session, inodo, Permisos.ESCRIBIR);
                    numero = inodo.numero();
                    // El archivo queda en la tabla de archivos abiertos mientras se edita.
                    apertura = session.abrirArchivo(new Ubicacion(numero, destino.nombre(), destino.padre()));
                    contenido = new String(fs.leer(numero), StandardCharsets.UTF_8);
                }
            }

            // La edicion ocurre fuera del bloque synchronized: mientras el usuario
            // escribe, las demas terminales pueden seguir usando el disco.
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

    // Crea el archivo nuevo a nombre del usuario (permisos 64, igual que touch) y le escribe el texto.
    // Si el texto no cabe, se borra el archivo recien creado para no dejarlo vacio.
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
