package filesystem.users;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import filesystem.core.FileSystem;
import filesystem.structures.Directory;
import filesystem.structures.DirectoryEntry;
import filesystem.structures.Inode;

/**
 * Administra los usuarios y los grupos. Los guarda juntos en un archivo interno del disco llamado
 * .usuarios.
 */
public final class UserManager {
    private static final String ARCHIVO = ".usuarios";
    private static final String CABECERA = "PY3-USUARIOS-1";
    // Grupo comun al que pertenecen todos los usuarios. Como los permisos solo tienen dos digitos,
    // uno para el dueno y otro para el grupo, las carpetas compartidas como / y /user usan este
    // grupo para que cualquier usuario pueda entrar en ellas.
    public static final String GRUPO_USUARIOS = "users";
    public static final int GID_USUARIOS = 1;
    private final FileSystem fs;

    public UserManager(FileSystem fs) {
        this.fs = fs;
    }

    public record Registro(List<User> usuarios, List<Group> grupos) {
        public Registro {
            usuarios = List.copyOf(usuarios);
            grupos = List.copyOf(grupos);
        }
    }

    public void inicializarRoot(char[] contrasena) throws IOException {
        if (contrasena.length == 0) {
            throw new IllegalArgumentException("La contrasena de root no puede estar vacia");
        }
        synchronized (fs) {
            Registro actual = cargar();
            if (!actual.usuarios().isEmpty() || !actual.grupos().isEmpty()) {
                throw new IOException("El registro de cuentas ya fue inicializado");
            }

            String sal = Passwords.generarSal();
            String hash;
            try {
                hash = Passwords.calcularHash(contrasena, sal);
            } catch (GeneralSecurityException error) {
                throw new IOException("No se pudo proteger la contrasena de root", error);
            }

            User root = new User(0, "root", "root", 0, "/root", hash, sal);
            Group grupo = new Group(0, "root");
            grupo.agregarMiembro(root.getNombreUsuario());
            Group usuarios = new Group(GID_USUARIOS, GRUPO_USUARIOS);
            usuarios.agregarMiembro(root.getNombreUsuario());
            fs.crearEntrada(FileSystem.INODO_RAIZ, "root", Inode.Tipo.DIRECTORIO, 0, 0, 070);
            // La raiz queda a nombre de root y del grupo users. Root puede hacer todo y los demas
            // usuarios pueden ver su contenido y entrar, pero no crear nada en ella.
            fs.cambiarAtributos(FileSystem.INODO_RAIZ, 0, GID_USUARIOS, 075);
            guardar(new Registro(List.of(root), List.of(grupo, usuarios)));
        }
    }

    public void crearGrupo(String nombre) throws IOException {
        validarNombreNuevo(nombre);
        synchronized (fs) {
            Registro actual = cargar();
            List<Group> grupos = new ArrayList<>(actual.grupos());
            grupos.add(nuevoGrupo(grupos, nombre));
            guardar(new Registro(actual.usuarios(), grupos));
        }
    }

    public void crearUsuario(String nombre, String nombreCompleto, String grupo, char[] contrasena)
            throws IOException {
        validarNombreNuevo(nombre);
        validarCampo(nombreCompleto);
        if (nombreCompleto.isBlank() || contrasena.length == 0) {
            throw new IllegalArgumentException("El nombre completo y la contrasena son obligatorios");
        }

        synchronized (fs) {
            Registro actual = cargar();
            List<User> usuarios = new ArrayList<>(actual.usuarios());
            if (usuarios.stream().anyMatch(usuario -> usuario.getNombreUsuario().equals(nombre))) {
                throw new IOException("El usuario ya existe: " + nombre);
            }

            List<Group> grupos = new ArrayList<>(actual.grupos());
            Group principal;
            if (grupo == null) {
                principal = nuevoGrupo(grupos, nombre);
                grupos.add(principal);
            } else {
                principal = grupos.stream().filter(elemento -> elemento.getNombre().equals(grupo))
                        .findFirst().orElseThrow(() -> new IOException("El grupo no existe: " + grupo));
            }

            int uid = Math.incrementExact(usuarios.stream().mapToInt(User::getUid).max().orElse(0));
            String sal = Passwords.generarSal();
            String hash;
            try {
                hash = Passwords.calcularHash(contrasena, sal);
            } catch (GeneralSecurityException error) {
                throw new IOException("No se pudo proteger la contrasena", error);
            }
            usuarios.add(new User(uid, nombre, nombreCompleto, principal.getGid(), "/user/" + nombre, hash, sal));
            principal.agregarMiembro(nombre);
            // Todo usuario nuevo entra tambien al grupo users, para que pueda usar / y /user. Si el
            // disco se formateo con una version anterior que no tenia este grupo, este paso
            // simplemente se salta.
            Group comun = grupos.stream().filter(elemento -> elemento.getNombre().equals(GRUPO_USUARIOS))
                    .findFirst().orElse(null);
            if (comun != null) {
                comun.agregarMiembro(nombre);
            }
            Registro nuevo = new Registro(usuarios, grupos);
            validar(nuevo);

            int padre = obtenerDirectorioUsuarios(comun == null ? 0 : comun.getGid());
            fs.crearEntrada(padre, nombre, Inode.Tipo.DIRECTORIO, uid, principal.getGid(), 070);
            try {
                guardar(nuevo);
            } catch (IOException error) {
                revertirHomeSiNoSeGuardo(padre, nombre, error);
                throw error;
            }
        }
    }

    // Devuelve la carpeta /user y la crea si todavia no existe. Se crea con el grupo users para que
    // todos los usuarios puedan entrar en ella.
    private int obtenerDirectorioUsuarios(int gidUsuarios) throws IOException {
        int raiz = FileSystem.INODO_RAIZ;
        DirectoryEntry entrada = fs.leerDirectorio(raiz).buscar("user");
        if (entrada == null) {
            fs.crearEntrada(raiz, "user", Inode.Tipo.DIRECTORIO, 0, gidUsuarios, 075);
            entrada = fs.leerDirectorio(raiz).buscar("user");
        }
        return entrada.inodo();
    }

    private void revertirHomeSiNoSeGuardo(int padre, String nombre, IOException error) {
        try {
            // Si guardar el registro fallo, se revisa si el usuario nuevo alcanzo a quedar
            // guardado. Si no quedo, se borra la carpeta personal que se le habia creado.
            if (cargar().usuarios().stream().noneMatch(usuario -> usuario.getNombreUsuario().equals(nombre))) {
                Directory directorio = fs.leerDirectorio(padre);
                DirectoryEntry home = directorio.eliminar(nombre);
                fs.guardarDirectorio(padre, directorio);
                fs.eliminar(home.inodo());
            }
        } catch (IOException restauracion) {
            error.addSuppressed(restauracion);
        }
    }

    private static Group nuevoGrupo(List<Group> grupos, String nombre) throws IOException {
        if (grupos.stream().anyMatch(grupo -> grupo.getNombre().equals(nombre))) {
            throw new IOException("El grupo ya existe: " + nombre);
        }
        int gid = Math.incrementExact(grupos.stream().mapToInt(Group::getGid).max().orElse(0));
        return new Group(gid, nombre);
    }

    private static void validarNombreNuevo(String nombre) {
        validarNombre(nombre);
        DirectoryEntry.validarNombre(nombre);
        if (nombre.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("El nombre no puede contener espacios");
        }
    }

    public void cambiarContrasena(User actor, String nombre, char[] actual, char[] nueva) throws IOException {
        if (!actor.isRoot() && !actor.getNombreUsuario().equals(nombre)) {
            throw new IOException("Solo root puede cambiar la contrasena de otro usuario");
        }
        if (nueva.length == 0) {
            throw new IOException("La contrasena no puede estar vacia");
        }

        synchronized (fs) {
            Registro registro = cargar();
            List<User> usuarios = new ArrayList<>(registro.usuarios());
            for (int i = 0; i < usuarios.size(); i++) {
                User usuario = usuarios.get(i);
                if (!usuario.getNombreUsuario().equals(nombre)) {
                    continue;
                }
                if (actor.getUid() == usuario.getUid()
                        && (actual == null || autenticar(nombre, actual) == null)) {
                    throw new IOException("La contrasena actual es incorrecta");
                }
                String sal = Passwords.generarSal();
                try {
                    String hash = Passwords.calcularHash(nueva, sal);
                    usuarios.set(i, new User(usuario.getUid(), nombre, usuario.getNombreCompleto(),
                            usuario.getGid(), usuario.getHome(), hash, sal));
                } catch (GeneralSecurityException error) {
                    throw new IOException("No se pudo proteger la contrasena", error);
                }
                guardar(new Registro(usuarios, registro.grupos()));
                return;
            }
            throw new IOException("El usuario no existe: " + nombre);
        }
    }

    public User autenticar(String nombre, char[] contrasena) throws IOException {
        for (User usuario : cargar().usuarios()) {
            if (!usuario.getNombreUsuario().equals(nombre)) {
                continue;
            }
            try {
                String hash = Passwords.calcularHash(contrasena, usuario.getSalt());
                if (MessageDigest.isEqual(hash.getBytes(StandardCharsets.US_ASCII),
                        usuario.getHashContrasena().getBytes(StandardCharsets.US_ASCII))) {
                    return usuario;
                }
                return null;
            } catch (GeneralSecurityException | IllegalArgumentException error) {
                throw new IOException("No se pudo verificar la contrasena", error);
            }
        }
        return null;
    }

    public Registro cargar() throws IOException {
        synchronized (fs) {
            DirectoryEntry entrada = buscarArchivo();
            if (entrada == null) {
                return new Registro(List.of(), List.of());
            }
            byte[] datos = fs.leer(exigirArchivo(entrada));
            if (datos.length == 0) {
                return new Registro(List.of(), List.of());
            }

            Iterator<String> lineas = new String(datos, StandardCharsets.UTF_8).lines().iterator();
            if (!lineas.next().equals(CABECERA)) {
                throw new IOException("Formato del registro de usuarios desconocido");
            }
            List<User> usuarios = new ArrayList<>();
            List<Group> grupos = new ArrayList<>();
            try {
                while (lineas.hasNext()) {
                    String linea = lineas.next();
                    if (linea.startsWith("G:")) {
                        grupos.add(Group.desdeLinea(linea.substring(2)));
                    } else if (linea.startsWith("U:") && lineas.hasNext()) {
                        String usuario = linea.substring(2);
                        String sombra = lineas.next();
                        if (!sombra.startsWith("S:") || !sombra.substring(2).split(":", -1)[0]
                                .equals(usuario.split(":", -1)[0])) {
                            throw new IllegalArgumentException("Credencial sin usuario correspondiente");
                        }
                        usuarios.add(User.desdeLineas(usuario, sombra.substring(2)));
                    } else {
                        throw new IllegalArgumentException("Tipo de registro invalido");
                    }
                }
                Registro registro = new Registro(usuarios, grupos);
                validar(registro);
                return registro;
            } catch (IllegalArgumentException error) {
                throw new IOException("Registro de usuarios o grupos invalido", error);
            }
        }
    }

    public void guardar(Registro registro) throws IOException {
        validar(registro);
        StringBuilder texto = new StringBuilder(CABECERA).append('\n');
        for (Group grupo : registro.grupos()) {
            texto.append("G:").append(grupo.toLineaGroup()).append('\n');
        }
        for (User usuario : registro.usuarios()) {
            texto.append("U:").append(usuario.toLineaPasswd()).append('\n');
            texto.append("S:").append(usuario.toLineaShadow()).append('\n');
        }
        byte[] datos = texto.toString().getBytes(StandardCharsets.UTF_8);

        synchronized (fs) {
            DirectoryEntry entrada = buscarArchivo();
            if (entrada == null) {
                fs.crearEntrada(FileSystem.INODO_RAIZ, ARCHIVO, Inode.Tipo.ARCHIVO, 0, 0, 060);
                entrada = buscarArchivo();
            }
            fs.escribir(exigirArchivo(entrada), datos);
        }
    }

    // Devuelve el numero de i-nodo del archivo donde se guardan las cuentas, o -1 si todavia no
    // existe. Lo usan chmod, chown y chgrp para no modificarlo, porque si cambia su dueno o sus
    // permisos el disco deja de aceptarlo como registro de cuentas.
    public int inodoDelRegistro() throws IOException {
        DirectoryEntry entrada = buscarArchivo();
        return entrada == null ? -1 : entrada.inodo();
    }

    private DirectoryEntry buscarArchivo() throws IOException {
        return fs.leerDirectorio(FileSystem.INODO_RAIZ).buscar(ARCHIVO);
    }

    private int exigirArchivo(DirectoryEntry entrada) throws IOException {
        Inode inodo = fs.consultar(entrada.inodo());
        if (inodo.tipo() != Inode.Tipo.ARCHIVO || inodo.duenio() != 0
                || inodo.grupo() != 0 || inodo.permisos() != 060) {
            throw new IOException("La entrada reservada " + ARCHIVO + " no es un registro de cuentas");
        }
        return entrada.inodo();
    }

    private static void validar(Registro registro) {
        Set<Integer> gids = new HashSet<>();
        Set<String> nombresGrupos = new HashSet<>();
        for (Group grupo : registro.grupos()) {
            validarNombre(grupo.getNombre());
            if (grupo.getGid() < 0 || !gids.add(grupo.getGid()) || !nombresGrupos.add(grupo.getNombre())) {
                throw new IllegalArgumentException("ID invalido o grupo duplicado");
            }
        }

        Set<Integer> uids = new HashSet<>();
        Set<String> nombresUsuarios = new HashSet<>();
        for (User usuario : registro.usuarios()) {
            validarNombre(usuario.getNombreUsuario());
            validarCampo(usuario.getNombreCompleto());
            validarCampo(usuario.getHome());
            validarCampo(usuario.getHashContrasena());
            validarCampo(usuario.getSalt());
            if (usuario.getUid() < 0 || !uids.add(usuario.getUid()) || !nombresUsuarios.add(usuario.getNombreUsuario())
                    || !gids.contains(usuario.getGid())) {
                throw new IllegalArgumentException("Usuario duplicado, ID invalido o grupo principal inexistente");
            }
        }
        for (Group grupo : registro.grupos()) {
            for (String miembro : grupo.getMiembros()) {
                if (!nombresUsuarios.contains(miembro)) {
                    throw new IllegalArgumentException("El grupo contiene un usuario inexistente");
                }
            }
        }
    }

    private static void validarNombre(String nombre) {
        validarCampo(nombre);
        if (nombre.isBlank() || nombre.contains(",")) {
            throw new IllegalArgumentException("Nombre de usuario o grupo invalido");
        }
    }

    private static void validarCampo(String texto) {
        if (texto == null || texto.indexOf(':') >= 0 || texto.indexOf('\n') >= 0 || texto.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Campo de usuario invalido");
        }
    }
}
