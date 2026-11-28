package filesystem;

import java.io.IOException;
import filesystem.disk.Disk;
import filesystem.disk.SuperBlock;

public class Main {
    public static void main(String[] args) throws IOException {
        SuperBlock superBlock = new SuperBlock("Prueba", 20480, 512);
        Disk disk = new Disk("Prueba.fs", superBlock);
        disk.writeBlock(5, "Hola PUTA".getBytes());
        byte[] datos = disk.readBlock(5);
        System.out.println("Iniciando File System...");
        System.out.println("Datos leídos: " + new String(datos));
        disk.close();
    }

}