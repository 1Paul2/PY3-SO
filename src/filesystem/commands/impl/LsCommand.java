package filesystem.commands.impl;

import filesystem.utils.ConsoleColors;
import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Group;
import filesystem.users.Permisos;
import filesystem.users.User;
import filesystem.users.UserManager;

public class LsCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        boolean recursivo = args.length > 0 && args[0].equals("-R");
        int inicioRuta = recursivo ? 1 : 0;
        if (args.length > inicioRuta + 1 || (args.length > inicioRuta && args[inicioRuta].startsWith("-"))) {
            Mensajes.aviso("Uso: ls [-R] [ruta]");
            return;
        }
        FileSystem fs = session.getFileSystem();
        if (fs == null) {
            Mensajes.error("ls: no hay un disco activo");
            return;
        }

        try {
            Ubicacion base = session.getDirectorioActual();
            Ubicacion inicio = args.length > inicioRuta ? PathResolver.resolver(fs, base, args[inicioRuta]) : base;
            // Se leen los usuarios y los grupos una sola vez, para poder mostrar sus nombres en
            // lugar de sus numeros.
            UserManager.Registro registro = new UserManager(fs).cargar();
            Map<Integer, String> duenios = new HashMap<>();
            for (User usuario : registro.usuarios()) {
                duenios.put(usuario.getUid(), usuario.getNombreUsuario());
            }
            Map<Integer, String> grupos = new HashMap<>();
            for (Group grupo : registro.grupos()) {
                grupos.put(grupo.getGid(), grupo.getNombre());
            }
            listar(session, fs, inicio, recursivo, duenios, grupos);
        } catch (IOException error) {
            Mensajes.error("ls: " + error.getMessage());
        }
    }

    private void listar(Session session, FileSystem fs, Ubicacion inicio, boolean recursivo,
            Map<Integer, String> duenios, Map<Integer, String> grupos) throws IOException {
        PathResolver.exigirDirectorio(fs, inicio);
        // Para ver el contenido de una carpeta hay que poder llegar hasta ella y tener permiso de
        // lectura, que vale 4, sobre ella.
        Permisos.exigirCamino(session, fs, inicio);
        Permisos.exigir(session, fs.consultar(inicio.inodo()), Permisos.LEER);
        ArrayDeque<Ubicacion> pendientes = new ArrayDeque<>();
        Set<Integer> visitados = new HashSet<>();
        pendientes.add(inicio);

        while (!pendientes.isEmpty()) {
            Ubicacion directorio = pendientes.removeFirst();
            if (!visitados.add(directorio.inodo())) {
                continue;
            }
            if (recursivo) {
                System.out.println(ConsoleColors.BOLD + directorio.rutaAbsoluta() + ":" + ConsoleColors.RESET);
                // En ls -R, si hay una subcarpeta que no se puede leer, se avisa y se sigue con las
                // demas.
                if (!Permisos.tiene(session, fs.consultar(directorio.inodo()), Permisos.LEER)) {
                    Mensajes.error("ls: " + directorio.rutaAbsoluta() + ": Permiso denegado");
                    continue;
                }
            }
            for (DirectoryEntry entrada : fs.leerDirectorio(directorio.inodo()).listar()) {
                Inode inodo = fs.consultar(entrada.inodo());
                boolean esDirectorio = inodo.tipo() == Inode.Tipo.DIRECTORIO;
                // Cada linea muestra el tipo, los permisos, el dueno, el grupo y el nombre. Si un
                // dueno o un grupo no tiene nombre registrado, se muestra su numero.
                String linea = String.format("%-10s %s  %-8s %-8s %s",
                        esDirectorio ? "[DIR]" : "[ARCHIVO]",
                        Permisos.texto(inodo.permisos()),
                        duenios.getOrDefault(inodo.duenio(), String.valueOf(inodo.duenio())),
                        grupos.getOrDefault(inodo.grupo(), String.valueOf(inodo.grupo())),
                        entrada.nombre());
                // Las carpetas se pintan de azul para distinguirlas de los archivos a simple vista.
                System.out.println(esDirectorio ? ConsoleColors.BLUE + linea + ConsoleColors.RESET : linea);
                if (recursivo && esDirectorio) {
                    pendientes.addLast(new Ubicacion(entrada.inodo(), entrada.nombre(), directorio));
                }
            }
        }
    }
}
