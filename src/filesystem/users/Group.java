package filesystem.users;

import java.util.ArrayList;
import java.util.List;

/**
 * Un grupo de usuarios. Tiene un nombre, un numero de grupo y la lista de los usuarios que son
 * miembros.
 */
public class Group {
    private final int gid;
    private final String nombre;
    private final List<String> miembros;

    public Group(int gid, String nombre) {
        this.gid = gid;
        this.nombre = nombre;
        this.miembros = new ArrayList<>();
    }

    public int getGid() {
        return gid;
    }

    public String getNombre() {
        return nombre;
    }

    public List<String> getMiembros() {
        return miembros;
    }

    // Agrega el usuario al grupo si todavia no estaba. Devuelve true si lo agrego y false si ya era
    // miembro.
    public boolean agregarMiembro(String nombreUsuario) {
        if (miembros.contains(nombreUsuario)) {
            return false;
        }
        miembros.add(nombreUsuario);
        return true;
    }

    public boolean esMiembro(String nombreUsuario) {
        return miembros.contains(nombreUsuario);
    }

    public String toLineaGroup() {
        return String.format("%s:%d:%s", nombre, gid, String.join(",", miembros));
    }

    public static Group desdeLinea(String linea) {
        String[] partes = linea.split(":", -1);

        if (partes.length != 3) {
            throw new IllegalArgumentException("Formato de linea invalido");
        }

        int gid = Integer.parseInt(partes[1]);
        String nombre = partes[0];
        Group grupo = new Group(gid, nombre);

        // Si el grupo no tiene miembros, el campo viene vacio. Se revisa antes porque separar un
        // texto vacio por comas daria un miembro sin nombre.
        if (!partes[2].isEmpty()) {
            for (String miembro : partes[2].split(",")) {
                grupo.agregarMiembro(miembro);
            }
        }
        return grupo;
    }

}
