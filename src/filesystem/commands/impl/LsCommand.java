package filesystem.commands.impl;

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

public class LsCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        boolean recursivo = args.length > 0 && args[0].equals("-R");
        int inicioRuta = recursivo ? 1 : 0;
        if (args.length > inicioRuta + 1 || (args.length > inicioRuta && args[inicioRuta].startsWith("-"))) {
            System.out.println("Uso: ls [-R] [ruta]");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            System.out.println("ls: no hay un disco activo");
            return;
        }

        try {
            Ubicacion base = session.getDirectorioActual();
            Ubicacion inicio = args.length > inicioRuta ? PathResolver.resolver(fs, base, args[inicioRuta]) : base;
            listar(fs, inicio, recursivo);
        } catch (IOException error) {
            System.out.println("ls: " + error.getMessage());
        }
    }

    private void listar(FileSystem fs, Ubicacion inicio, boolean recursivo) throws IOException {
        PathResolver.exigirDirectorio(fs, inicio);
        ArrayDeque<Ubicacion> pendientes = new ArrayDeque<>();
        Set<Integer> visitados = new HashSet<>();
        pendientes.add(inicio);

        while (!pendientes.isEmpty()) {
            Ubicacion directorio = pendientes.removeFirst();
            if (!visitados.add(directorio.inodo())) {
                continue;
            }
            if (recursivo) {
                System.out.println(directorio.rutaAbsoluta() + ":");
            }
            for (DirectoryEntry entrada : fs.leerDirectorio(directorio.inodo()).listar()) {
                boolean esDirectorio = fs.consultar(entrada.inodo()).tipo() == Inode.Tipo.DIRECTORIO;
                System.out.println((esDirectorio ? "[DIR] " : "[ARCHIVO] ") + entrada.nombre());
                if (recursivo && esDirectorio) {
                    pendientes.addLast(new Ubicacion(entrada.inodo(), entrada.nombre(), directorio));
                }
            }
        }
    }
}
