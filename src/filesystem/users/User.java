package filesystem.users;

/**
 * Un usuario del sistema. Guarda su nombre de usuario, su nombre completo, el hash de su
 * contrasena, su numero de usuario, su grupo principal y su carpeta personal.
 */
public class User {
    private final int uid;
    private final String nombreUsuario;
    private final String nombreCompleto;
    private final int gid;
    private final String home;
    private String hashContrasena;
    private String salt;

    public User(int uid, String nombreUsuario, String nombreCompleto, int gid, String home, String hashContrasena,
            String salt) {
        this.uid = uid;
        this.nombreUsuario = nombreUsuario;
        this.nombreCompleto = nombreCompleto;
        this.gid = gid;
        this.home = home;
        this.hashContrasena = hashContrasena;
        this.salt = salt;
    }

    public int getUid() {
        return uid;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public int getGid() {
        return gid;
    }

    public String getHome() {
        return home;
    }

    public String getHashContrasena() {
        return hashContrasena;
    }

    public String getSalt() {
        return salt;
    }

    public boolean isRoot() {
        return uid == 0;
    }

    public String toLineaPasswd() {
        return String.format("%s:%d:%d:%s:%s", nombreUsuario, uid, gid, nombreCompleto, home);
    }

    public String toLineaShadow() {
        return String.format("%s:%s:%s", nombreUsuario, salt, hashContrasena);
    }

    public static User desdeLineas(String lineaPasswd, String lineaShadow) {
        String[] partesPasswd = lineaPasswd.split(":", -1);
        String[] partesShadow = lineaShadow.split(":", -1);

        if (partesPasswd.length != 5 || partesShadow.length != 3) {
            throw new IllegalArgumentException("Formato de linea invalido");
        }

        String nombreUsuario = partesPasswd[0];
        int uid = Integer.parseInt(partesPasswd[1]);
        int gid = Integer.parseInt(partesPasswd[2]);
        String nombreCompleto = partesPasswd[3];
        String home = partesPasswd[4];

        String salt = partesShadow[1];
        String hashContrasena = partesShadow[2];

        return new User(uid, nombreUsuario, nombreCompleto, gid, home, hashContrasena, salt);
    }
}
