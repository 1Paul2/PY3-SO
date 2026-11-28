package filesystem.terminal;

import filesystem.disk.Disk;

/**
 * Estado de una terminal: usuario actual y directorio actual. Cada terminal
 * tiene la suya y todas comparten el mismo FileSystem.
 */
public class Session {
    private Disk disk;
    private boolean activa = true;

    public Disk getDisk() {
        return disk;
    }

    public void setDisk(Disk disk) {
        this.disk = disk;
    }

    public boolean isActiva() {
        return activa;
    }

    public void detener() {
        activa = false;
    }

}
