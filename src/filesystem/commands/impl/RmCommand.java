package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Destino;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.User;
import filesystem.users.UserManager;

public class RmCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        boolean recursivo = args.length > 0 && args[0].equals("-R");
        int inicio = recursivo ? 1 : 0;
        if (args.length <= inicio) {
            Mensajes.aviso("Uso: rm [-R] <ruta o patron> [...]");
            return;
        }
        if (session.getUsuarioActual() == null) {
            Mensajes.error("rm: se requiere una sesion de usuario activa");
            return;
        }

        FileSystem fs = session.getFileSystem();
        synchronized (fs) {
            for (int i = inicio; i < args.length; i++) {
                try {
                    borrarRuta(fs, session, args[i], recursivo);
                } catch (IOException error) {
                    Mensajes.error("rm: " + args[i] + ": " + error.getMessage());
                }
            }
        }
    }

    private void borrarRuta(FileSystem fs, Session session, String ruta, boolean recursivo) throws IOException {
        Ubicacion base = session.getDirectorioActual();
        Destino destino = PathResolver.resolverDestino(fs, base, ruta, session);
        Ubicacion padre = destino.padre();
        Permisos.exigir(session, fs.consultar(padre.inodo()), Permisos.ESCRIBIR | Permisos.EJECUTAR);

        String nombre = destino.nombre();
        boolean esPatron = nombre.indexOf('*') >= 0 || nombre.indexOf('?') >= 0;
        Pattern patron = esPatron ? compilarPatron(nombre) : null;
        if (esPatron) {
            Permisos.exigir(session, fs.consultar(padre.inodo()), Permisos.LEER);
        }

        List<DirectoryEntry> coincidencias = fs.leerDirectorio(padre.inodo()).listar().stream()
                .filter(entrada -> esPatron ? patron.matcher(entrada.nombre()).matches() : nombre.equals(entrada.nombre()))
                .toList();
        if (coincidencias.isEmpty()) {
            throw new IOException("No hay entradas que coincidan");
        }

        UserManager gestor = new UserManager(fs);
        int registro = gestor.inodoDelRegistro();
        List<String> homes = gestor.cargar().usuarios().stream().map(User::getHome).toList();
        for (DirectoryEntry entrada : coincidencias) {
            Ubicacion objetivo = new Ubicacion(entrada.inodo(), entrada.nombre(), padre);
            try {
                if (ruta.endsWith("/")) {
                    PathResolver.exigirDirectorio(fs, objetivo);
                }
                borrarEntrada(fs, session, objetivo, recursivo, registro, homes);
            } catch (IOException error) {
                Mensajes.error("rm: " + objetivo.rutaAbsoluta() + ": " + error.getMessage());
            }
        }
    }

    private void borrarEntrada(FileSystem fs, Session session, Ubicacion objetivo, boolean recursivo,
            int registro, List<String> homes) throws IOException {
        String ruta = objetivo.rutaAbsoluta();
        if (objetivo.inodo() == registro || homes.stream().anyMatch(home -> home.equals(ruta)
                || home.startsWith(ruta + "/"))) {
            throw new IOException("Entrada reservada del sistema o directorio HOME registrado");
        }
        for (Ubicacion actual = session.getDirectorioActual(); actual != null; actual = actual.padre()) {
            if (actual.inodo() == objetivo.inodo()) {
                throw new IOException("No se puede borrar el directorio actual ni uno de sus padres");
            }
        }

        ArrayDeque<Ubicacion> pendientes = new ArrayDeque<>();
        ArrayDeque<Ubicacion> ordenBorrado = new ArrayDeque<>();
        Set<Integer> directorios = new HashSet<>();
        pendientes.push(objetivo);
        while (!pendientes.isEmpty()) {
            Ubicacion actual = pendientes.pop();
            ordenBorrado.push(actual);
            Inode inodo = fs.consultar(actual.inodo());
            if (inodo.tipo() != Inode.Tipo.DIRECTORIO) {
                continue;
            }
            if (!directorios.add(actual.inodo())) {
                throw new IOException("Directorio repetido en el arbol");
            }
            Permisos.exigir(session, inodo, Permisos.LEER | Permisos.EJECUTAR);
            List<DirectoryEntry> hijos = fs.leerDirectorio(actual.inodo()).listar();
            if (hijos.isEmpty()) {
                continue;
            }
            if (!recursivo) {
                throw new IOException("El directorio no esta vacio. Usa -R para borrarlo");
            }
            Permisos.exigir(session, inodo, Permisos.ESCRIBIR);
            for (DirectoryEntry hijo : hijos) {
                pendientes.push(new Ubicacion(hijo.inodo(), hijo.nombre(), actual));
            }
        }

        // Arriba ya se revisaron los permisos de la carpeta y de todo lo que contiene. Recien
        // despues de comprobar que se puede borrar todo, se quitan las entradas una por una.
        for (Ubicacion entrada : ordenBorrado) {
            fs.borrarEntrada(entrada.padre().inodo(), entrada.nombre());
        }
    }

    private Pattern compilarPatron(String patron) {
        StringBuilder expresion = new StringBuilder();
        for (int i = 0; i < patron.length(); i++) {
            char caracter = patron.charAt(i);
            switch (caracter) {
                case '*' -> expresion.append(".*");
                case '?' -> expresion.append('.');
                default -> expresion.append(Pattern.quote(String.valueOf(caracter)));
            }
        }
        return Pattern.compile(expresion.toString(), Pattern.DOTALL);
    }
}
