package filesystem.commands.impl;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.editor.NoteEditor;
import filesystem.structures.Inode;
import filesystem.structures.OpenFileTable.Apertura;
import filesystem.terminal.Session;
import filesystem.users.Permisos;

public class NoteCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            System.out.println("Uso: note <archivo>");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            System.out.println("note: no hay un disco activo");
            return;
        }
        if (session.getUsuarioActual() == null) {
            System.out.println("note: se requiere una sesion de usuario activa");
            return;
        }

        Apertura apertura = null;
        try {
            int numero;
            String contenido;
            synchronized (fs) {
                Ubicacion ubicacion = PathResolver.resolver(fs, session.getDirectorioActual(), args[0], session);
                Permisos.exigirCamino(session, fs, ubicacion);
                Inode inodo = fs.consultar(ubicacion.inodo());
                // Editar es leer el contenido (4) y poder guardarlo despues (2).
                Permisos.exigir(session, inodo, Permisos.LEER | Permisos.ESCRIBIR);
                numero = inodo.numero();
                // El archivo queda en la tabla de archivos abiertos mientras se edita.
                apertura = fs.abrirArchivo(numero);
                contenido = new String(fs.leer(numero), StandardCharsets.UTF_8);
            }

            // La edicion ocurre fuera del bloque synchronized: mientras el usuario
            // escribe, las demas terminales pueden seguir usando el disco.
            NoteEditor editor = new NoteEditor(contenido);
            if (editor.editar(session.getEntrada(), args[0])) {
                fs.escribir(numero, editor.contenido().getBytes(StandardCharsets.UTF_8));
                System.out.println("Cambios guardados");
            } else {
                System.out.println("No se guardaron cambios");
            }
        } catch (IOException error) {
            System.out.println("note: " + args[0] + ": " + error.getMessage());
        } finally {
            if (apertura != null) {
                apertura.close();
            }
        }
    }
}
