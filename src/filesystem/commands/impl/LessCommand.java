package filesystem.commands.impl;

import filesystem.utils.Mensajes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;
import filesystem.commands.Command;
import filesystem.core.FileSystem;
import filesystem.core.PathResolver;
import filesystem.structures.Inode;
import filesystem.structures.TablaArchivosTerminal;
import filesystem.terminal.Session;
import filesystem.users.Permisos;

public class LessCommand implements Command {
    private static final int LINEAS_POR_PAGINA = 20;

    @Override
    public void execute(Session session, String[] args) {
        if (args.length != 1) {
            Mensajes.aviso("Uso: less <archivo>");
            return;
        }
        if (session.getUsuarioActual() == null) {
            Mensajes.error("less: se requiere una sesion de usuario activa");
            return;
        }

        FileSystem fs = session.getFileSystem();
        TablaArchivosTerminal.Abierto apertura = null;
        try {
            byte[] contenido;
            synchronized (fs) {
                var ubicacion = PathResolver.resolver(fs, session.getDirectorioActual(), args[0], session);
                Permisos.exigirCamino(session, fs, ubicacion);
                Inode inodo = fs.consultar(ubicacion.inodo());
                Permisos.exigir(session, inodo, Permisos.LEER);
                apertura = session.abrirArchivo(ubicacion);
                contenido = fs.leer(inodo.numero());
            }
            paginar(session.getEntrada(), new String(contenido, StandardCharsets.UTF_8).lines().toList());
        } catch (IOException error) {
            Mensajes.error("less: " + error.getMessage());
        } finally {
            if (apertura != null) {
                apertura.close();
            }
        }
    }

    private void paginar(Scanner entrada, List<String> lineas) {
        int desde = 0;
        while (true) {
            int hasta = Math.min(desde + LINEAS_POR_PAGINA, lineas.size());
            for (int i = desde; i < hasta; i++) {
                System.out.println(lineas.get(i));
            }
            boolean fin = hasta == lineas.size();
            System.out.print(fin ? "(fin, q para salir) " : "(Enter para continuar, q para salir) ");
            if (!entrada.hasNextLine() || entrada.nextLine().strip().equals("q")) {
                return;
            }
            desde = hasta;
        }
    }
}
