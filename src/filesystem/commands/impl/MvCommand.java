package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.util.ArrayDeque;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.core.PathResolver.Destino;
import filesystem.core.PathResolver.Ubicacion;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;
import filesystem.terminal.Session;
import filesystem.users.Permisos;
import filesystem.users.UserManager;

public class MvCommand implements Command {
    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 2) {
            Mensajes.aviso("Uso: mv <origen> <destino>");
            return;
        }
        if (session.getUsuarioActual() == null) {
            Mensajes.error("mv: se requiere una sesion de usuario activa");
            return;
        }

        FileSystem fs = session.getFileSystem();
        try {
            synchronized (fs) {
                Ubicacion base = session.getDirectorioActual();
                Ubicacion origen = PathResolver.resolver(fs, base, args[0], session);
                if (origen.padre() == null) {
                    throw new IOException("No se puede mover la raiz");
                }
                exigirEscritura(fs, session, origen.padre());
                Destino destino = obtenerDestino(fs, session, base, args[1], origen.nombre());
                exigirEscritura(fs, session, destino.padre());
                if (origen.padre().inodo() == destino.padre().inodo() && origen.nombre().equals(destino.nombre())) {
                    return;
                }

                UserManager gestor = new UserManager(fs);
                if (origen.inodo() == gestor.inodoDelRegistro()) {
                    throw new IOException("El registro de cuentas es un archivo reservado");
                }
                if (fs.consultar(origen.inodo()).tipo() == Inode.Tipo.DIRECTORIO) {
                    for (Ubicacion carpeta = destino.padre(); carpeta != null; carpeta = carpeta.padre()) {
                        if (carpeta.inodo() == origen.inodo()) {
                            throw new IOException("No se puede mover un directorio dentro de si mismo");
                        }
                    }
                    String ruta = origen.rutaAbsoluta();
                    if (gestor.cargar().usuarios().stream()
                            .anyMatch(usuario -> usuario.getHome().equals(ruta) || usuario.getHome().startsWith(ruta + "/"))) {
                        throw new IOException("No se puede mover un directorio HOME registrado ni una carpeta que lo contiene");
                    }
                }

                fs.moverEntrada(origen.padre().inodo(), origen.nombre(), destino.padre().inodo(), destino.nombre());
                session.setDirectorioActual(actualizarRuta(base, origen, destino));
            }
        } catch (IOException | IllegalArgumentException error) {
            Mensajes.error("mv: " + error.getMessage());
        }
    }

    private Destino obtenerDestino(FileSystem fs, Session session, Ubicacion base, String ruta, String nombre)
            throws IOException {
        if (ruta.endsWith("/") || ruta.equals(".") || ruta.equals("..")
                || ruta.endsWith("/.") || ruta.endsWith("/..")) {
            Ubicacion carpeta = PathResolver.resolver(fs, base, ruta, session);
            PathResolver.exigirDirectorio(fs, carpeta);
            return new Destino(carpeta, nombre);
        }

        Destino destino = PathResolver.resolverDestino(fs, base, ruta, session);
        Permisos.exigir(session, fs.consultar(destino.padre().inodo()), Permisos.EJECUTAR);
        DirectoryEntry entrada = fs.leerDirectorio(destino.padre().inodo()).buscar(destino.nombre());
        if (entrada != null && fs.consultar(entrada.inodo()).tipo() == Inode.Tipo.DIRECTORIO) {
            return new Destino(new Ubicacion(entrada.inodo(), entrada.nombre(), destino.padre()), nombre);
        }
        return destino;
    }

    private void exigirEscritura(FileSystem fs, Session session, Ubicacion carpeta) throws IOException {
        Permisos.exigir(session, fs.consultar(carpeta.inodo()), Permisos.ESCRIBIR | Permisos.EJECUTAR);
    }

    private Ubicacion actualizarRuta(Ubicacion actual, Ubicacion origen, Destino destino) {
        ArrayDeque<Ubicacion> descendientes = new ArrayDeque<>();
        Ubicacion carpeta = actual;
        while (carpeta != null && carpeta.inodo() != origen.inodo()) {
            descendientes.addFirst(carpeta);
            carpeta = carpeta.padre();
        }
        if (carpeta == null) {
            return actual;
        }
        Ubicacion nueva = new Ubicacion(origen.inodo(), destino.nombre(), destino.padre());
        for (Ubicacion descendiente : descendientes) {
            nueva = new Ubicacion(descendiente.inodo(), descendiente.nombre(), nueva);
        }
        return nueva;
    }
}
