package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;

public class WhereisCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length < 1 || args.length > 2 || args[0].contains("/")) {
            Mensajes.aviso("Uso: whereis <nombre de archivo> [directorio]");
            return;
        }
        if (session.getUsuarioActual() == null) {
            Mensajes.error("whereis: se requiere una sesion de usuario activa");
            return;
        }

        FileSystem fs = session.getFileSystem();
        try {
            synchronized (fs) {
                Ubicacion base = session.getDirectorioActual();
                Ubicacion inicio = args.length == 2 ? PathResolver.resolver(fs, base, args[1], session) : base;
                PathResolver.exigirDirectorio(fs, inicio);
                Permisos.exigirCamino(session, fs, inicio);
                Permisos.exigir(session, fs.consultar(inicio.inodo()), Permisos.LEER | Permisos.EJECUTAR);
                if (!buscar(fs, session, inicio, args[0])) {
                    Mensajes.error("whereis: no se encontro " + args[0]);
                }
            }
        } catch (IOException error) {
            Mensajes.error("whereis: " + error.getMessage());
        }
    }

    private boolean buscar(FileSystem fs, Session session, Ubicacion inicio, String nombre) throws IOException {
        ArrayDeque<Ubicacion> pendientes = new ArrayDeque<>();
        Set<Integer> visitados = new HashSet<>();
        boolean encontrado = false;
        pendientes.add(inicio);
        while (!pendientes.isEmpty()) {
            Ubicacion directorio = pendientes.removeFirst();
            if (!visitados.add(directorio.inodo())) {
                continue;
            }
            for (DirectoryEntry entrada : fs.leerDirectorio(directorio.inodo()).listar()) {
                Inode inodo = fs.consultar(entrada.inodo());
                Ubicacion ubicacion = new Ubicacion(entrada.inodo(), entrada.nombre(), directorio);
                if (inodo.tipo() == Inode.Tipo.DIRECTORIO) {
                    if (Permisos.tiene(session, inodo, Permisos.LEER | Permisos.EJECUTAR)) {
                        pendientes.addLast(ubicacion);
                    }
                } else if (entrada.nombre().equals(nombre)) {
                    System.out.println(ubicacion.rutaAbsoluta());
                    encontrado = true;
                }
            }
        }
        return encontrado;
    }
}
