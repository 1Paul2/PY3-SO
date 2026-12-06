# Proyecto #3 — Sistema de Archivos (Sistemas Operativos)

# Integrantes:

**2024129001 - Poll Anthony Garro Vargas**
**2023379891 - Quiriat Mata Araya** 

# Estado del proyecto: Completo (5)

Todos los comandos y supuestos del enunciado están implementados (ver [Objetivos alcanzados](#objetivos-alcanzados)).

---

# Documentación:

# myFileSystem — Sistema de Archivos

**Curso:** IC-6600 Principios de Sistemas Operativos

**Profesor:** Ing. Cristian Campos Agüero

**Autores:** Poll Anthony Garro Vargas — 2024129001 

· Quiriat Mata Araya — 2023379891

**Universidad:** Instituto Tecnológico de Costa Rica (TEC)

## Descripción general

Aplicación de consola en Java que simula un **sistema de archivos** dentro de un
**disco virtual**: un archivo `.fs` del sistema operativo real que hace de disco.

El comando `format` crea el disco con el tamaño y el tamaño de bloque que elige el
usuario. Escribe el **MBR / superbloque**, los **mapas de bits** de bloques e
i-nodos y la **tabla de i-nodos**, y crea al usuario **root** con su carpeta HOME.
A partir de ahí se pueden crear usuarios, grupos, carpetas y archivos, cambiar
permisos y dueños, editar archivos con el editor **note** y abrir **varias
terminales** sobre el mismo disco.

Todo lo que se crea queda guardado en bloques del disco virtual, así que al volver
a abrir el `.fs` los datos siguen ahí. Los comandos `infoFS` y `viewFCB` muestran
el contenido de las estructuras internas para comprobarlo.

---

## Objetivos alcanzados

- **format**: crea el disco `.fs` con nombre, tamaño (1–512 MB) y tamaño de bloque (512, 1024, 2048 o 4096 bytes). Escribe el MBR / superbloque en el bloque 0, crea los mapas de bits y la tabla de i-nodos, pide la contraseña de root (con confirmación) y crea `/root`.
- **Estrategia de asignación indexada**: cada archivo tiene un i-nodo con **10 punteros directos + 1 indirecto** (Silberschatz 14.4.3).
- **Espacio libre y ocupado** con **mapas de bits** de bloques y de i-nodos (Silberschatz 14.5.1), guardados en el disco.
- **Directorios** con entradas de tamaño fijo (nombre + número de i-nodo) guardadas en los bloques de datos de la carpeta, y estructura de árbol con `/`, `/root` y `/user/<usuario>`.
- **Usuarios y grupos** guardados dentro del disco, con contraseñas protegidas (hash PBKDF2 con sal). Grupos `root` y `users` creados por defecto.
- **Permisos** de dos dígitos (dueño y grupo) revisados en todos los comandos; root siempre tiene permiso.
- **Tabla de archivos abiertos** en dos niveles: una del sistema (cuántas veces está abierto cada i-nodo) y una por terminal (descriptor, i-nodo, ruta y hora de apertura).
- Los **25 comandos** del enunciado, incluidas las opciones `-R` de `rm`, `ls`, `chown` y `chgrp`, y los patrones `*` y `?` de `rm`.
- **Editor note**: abre el archivo solo con los permisos necesarios, se sale con **Ctrl+X** y pregunta si se guardan los cambios.
- **Varias terminales** sobre el mismo disco con `newterm`, cada una con su propio usuario, carpeta actual y archivos abiertos.
- **Dos formas de ejecución**: `java myFileSystem` y `java myFileSystem miDiscoDuro.fs`.
- Estructuras **visibles y comprobables** con `infoFS`, `viewFCB`, `viewFilesOpen` y `ls`.

## Objetivos no alcanzados

- Ninguno de los requisitos funcionales del enunciado quedó sin implementar.

### Decisiones de diseño a tomar en cuenta

- **Estrategia indexada** en lugar de secuencial o lista: permite crecer un archivo sin buscar espacio contiguo y llegar a cualquier bloque sin recorrer una lista.
- **Un i-nodo por cada 4 bloques** del disco. Con 10 MB y bloques de 1024 bytes hay 2560 i-nodos.
- **Permisos de dos dígitos** (dueño y grupo), como en el ejemplo de `chmod 77`. Para que todos los usuarios puedan entrar a `/` y `/user` existe el grupo común `users`, al que se agrega cada usuario nuevo.
- **chown solo lo puede usar root**, igual que en Linux: si cualquiera pudiera regalar archivos, podría dejarle a otro usuario archivos que no pidió. `chmod` y `chgrp` los puede usar el dueño del archivo o root.
- **useradd y groupadd** requieren estar como root. Si `useradd` no recibe un grupo, crea uno con el nombre del usuario (como Linux).
- **El editor note sale con Ctrl+X seguido de Enter.** Una consola de Java no recibe las teclas hasta que se presiona Enter, por eso también se aceptan `:x` y `^X`.
- **Las terminales extra se abren en otra ventana** y se conectan a la terminal principal, que es la única que tiene el disco abierto. Así todas ven los mismos datos al mismo tiempo.
- **format solo se puede usar en la terminal principal** y con las demás terminales cerradas, porque borra el disco que todas están usando.

---

## Cómo ejecutar

Requiere **Java 17 o superior**. Todo se hace desde la raíz del repositorio:

```powershell
# PowerShell (Windows)
javac -encoding UTF-8 -d . (Get-ChildItem src -Recurse -Filter *.java).FullName
java myFileSystem                  # sin disco: se usa format para crear uno
java myFileSystem miDiscoDuro.fs   # abre un disco existente y pide iniciar sesión
```

```bash
# Bash (Linux / macOS / Git Bash)
javac -encoding UTF-8 -d . $(find src -name '*.java')
java myFileSystem
java myFileSystem miDiscoDuro.fs
```

- `javac` compila el código de `src` y deja las clases en la raíz (`myFileSystem.class` y la carpeta `filesystem` con las demás). Solo se repite cuando cambia el código.
- Después, el programa se inicia siempre con `java myFileSystem` o `java myFileSystem miDiscoDuro.fs`. El disco `.fs` se crea en la raíz del repositorio.
- Las clases compiladas y los discos `.fs` no se suben al repositorio (están en `.gitignore`).

También se puede ejecutar `filesystem.Main` desde el IDE. La clase `myFileSystem`
(sin paquete) solo llama a `filesystem.Main`.

Al abrir un disco existente se piden el usuario y la contraseña (3 intentos). Al
formatear, la sesión queda iniciada como root en `/root`.

---

## Estructura de paquetes

```
src
├── myFileSystem.java              (punto de entrada: java myFileSystem)
└── filesystem
    ├── Main.java
    ├── disk
    │   ├── Disk.java              (lee y escribe bloques del archivo .fs)
    │   ├── SuperBlock.java        (MBR / superbloque, bloque 0)
    │   └── Bitmap.java            (mapa de bits de bloques e i-nodos)
    ├── structures
    │   ├── Inode.java             (FCB de 128 bytes)
    │   ├── InodeTable.java        (tabla de i-nodos)
    │   ├── Directory.java
    │   ├── DirectoryEntry.java    (entrada de 64 bytes)
    │   ├── OpenFileTable.java     (archivos abiertos del sistema)
    │   └── TablaArchivosTerminal.java (archivos abiertos de cada terminal)
    ├── core
    │   ├── FileSystem.java        (crear, leer, escribir, mover, borrar)
    │   └── PathResolver.java      (rutas absolutas, relativas, . y ..)
    ├── users
    │   ├── User.java / Group.java
    │   ├── UserManager.java       (registro de cuentas en el disco)
    │   ├── Passwords.java         (hash de contraseñas)
    │   └── Permisos.java          (regla de protección)
    ├── terminal
    │   ├── Terminal.java / Prompt.java / Session.java
    │   ├── GestorTerminales.java  (newterm)
    │   ├── TerminalRemota.java    (ventana de una terminal extra)
    │   └── SalidaPorTerminal.java
    ├── editor
    │   └── NoteEditor.java
    ├── commands
    │   ├── Command.java / CommandFactory.java
    │   └── impl                   (un archivo por comando)
    └── utils
        └── ConsoleColors.java
```

- **disk**: el disco virtual y sus bloques de control (superbloque y mapas de bits).
- **structures**: las estructuras que se guardan en el disco (i-nodos, directorios) y las tablas de archivos abiertos, que están en memoria.
- **core**: las operaciones del sistema de archivos sobre esas estructuras.
- **users**: cuentas, grupos y permisos.
- **terminal**: la consola, la sesión de cada terminal y las terminales múltiples.
- **commands**: cada comando es una clase que implementa `Command`; `CommandFactory` los registra por nombre.

### Orden de dependencias

```
myFileSystem          ->  filesystem.Main
Main                  ->  terminal.Session, terminal.Terminal, disk.Disk
terminal.Terminal     ->  commands.CommandFactory, terminal.Prompt
commands.impl.*       ->  core.FileSystem, core.PathResolver, users.Permisos, users.UserManager
core.FileSystem       ->  disk.Disk, disk.Bitmap, structures.InodeTable, structures.Directory,
                          structures.OpenFileTable
disk.Disk             ->  disk.SuperBlock
terminal.GestorTerminales -> terminal.Session, terminal.Terminal, terminal.SalidaPorTerminal
```

---

## Flujo de un comando

```
Usuario escribe "cat docs/hola.txt"
      │
      ▼
Terminal ──► CommandFactory busca "cat" ──► CatCommand.execute(session, args)
      │
      ▼
PathResolver: /root/docs/hola.txt ──► i-nodo 4
      │
      ▼
Permisos: ¿puede entrar a /, /root, /root/docs? ¿puede leer el archivo?
      │                                     └── no ──► "Permiso denegado"
      ▼
Tabla de archivos abiertos: abrir (sistema + terminal)
      │
      ▼
FileSystem.leer(4): i-nodo ──► punteros ──► bloques de datos ──► contenido
      │
      ▼
Se muestra el contenido y se cierra el archivo
```

---

## Mapa del disco

El disco se divide en zonas consecutivas. Ejemplo con **10 MB y bloques de 1024
bytes** (10240 bloques), como lo muestran `format` e `infoFS`:

| Bloques | Zona | Contenido |
|---|---|---|
| 0 | **MBR / superbloque** | Datos del volumen (ver tabla siguiente) |
| 1 – 2 | **Mapa de bits de bloques** | 1 bit por bloque: 1 = ocupado, 0 = libre |
| 3 | **Mapa de bits de i-nodos** | 1 bit por i-nodo |
| 4 – 323 | **Tabla de i-nodos** | 2560 i-nodos de 128 bytes (8 por bloque) |
| 324 – 10239 | **Datos** | Contenido de archivos y carpetas, y bloques indirectos |

Los bloques de las primeras cuatro zonas se marcan como ocupados al formatear, por
eso un disco recién formateado ya muestra espacio utilizado en `infoFS`.

### Superbloque (bloque 0, 76 bytes)

| Campo | Bytes | Ejemplo |
|---|---|---|
| Número mágico | 4 | `0x50593346` (identifica un disco de este sistema) |
| Nombre del sistema de archivos | 32 | `miFS` |
| Total de bloques | 4 | `10240` |
| Tamaño de bloque | 4 | `1024` |
| Total de i-nodos | 4 | `2560` |
| Inicio del mapa de bits de bloques | 4 | `1` |
| Inicio del mapa de bits de i-nodos | 4 | `3` |
| Inicio de la tabla de i-nodos | 4 | `4` |
| Inicio de los datos | 4 | `324` |
| Estrategia de asignación | 4 | `3` (indexada) |
| Fecha de formateo | 8 | milisegundos |

Al abrir un disco se valida el número mágico y que las zonas coincidan con el
tamaño del archivo; si no, se rechaza como disco inválido.

### I-nodo / FCB (128 bytes)

| Campo | Bytes |
|---|---|
| Tipo (archivo o directorio) | 4 |
| Dueño (uid) | 4 |
| Grupo (gid) | 4 |
| Permisos | 4 |
| Fecha de creación | 8 |
| Fecha de modificación | 8 |
| Tamaño en bytes | 4 |
| Cantidad de enlaces | 4 |
| 10 punteros directos | 40 |
| 1 puntero indirecto | 4 |

El nombre no está en el i-nodo sino en la entrada del directorio que apunta a él;
por eso un archivo puede tener varios nombres con `ln`. Un puntero en `0` significa
vacío (el bloque 0 es el superbloque y nunca guarda datos).

**Asignación indexada:** los primeros 10 bloques de un archivo se anotan en los
punteros directos. Si necesita más, se reserva un **bloque indirecto** que guarda
la lista de los bloques restantes (4 bytes por número de bloque). El tamaño máximo
de un archivo es `(10 + tamaño de bloque / 4) × tamaño de bloque`:

| Bloque | Bloques por archivo | Tamaño máximo |
|---|---|---|
| 512 | 138 | 69 KB |
| 1024 | 266 | 266 KB |
| 2048 | 522 | 1 MB |
| 4096 | 1034 | 4 MB |

### Entrada de directorio (64 bytes)

| Campo | Bytes |
|---|---|
| Número de i-nodo | 4 |
| Nombre en UTF-8, terminado en cero | 60 |

Una carpeta es un i-nodo de tipo directorio cuyos bloques de datos guardan sus
entradas. El i-nodo 0 es la raíz `/`.

### Registro de cuentas

Los usuarios y grupos se guardan en el archivo reservado `/.usuarios` (dueño root,
permisos `60`), dentro del mismo disco:

```
PY3-USUARIOS-1
G:root:0:root
G:users:1:root,ccampos
G:ccampos:2:ccampos                                (grupo:gid:miembros)
U:ccampos:1:2:Cristian Campos A:/user/ccampos     (usuario:uid:gid:nombre completo:HOME)
S:ccampos:<sal>:<hash>                             (contraseña protegida)
```

Las contraseñas no se guardan: se guarda un **hash PBKDF2-HMAC-SHA256** con una
sal aleatoria por usuario. Ningún comando puede borrar, mover ni enlazar este archivo.

---

## Usuarios, grupos y permisos

| Carpeta | Dueño:grupo | Permisos |
|---|---|---|
| `/` | root:users | `75` (rwxr-x) |
| `/root` | root:root | `70` (rwx---) |
| `/user` | root:users | `75` (rwxr-x), se crea con el primer `useradd` |
| `/user/<usuario>` | usuario:grupo principal | `70` (rwx---) |

- Carpetas nuevas: permisos **`75`**. Archivos nuevos: **`64`** (el dueño lee y escribe, el grupo solo lee). Quedan a nombre del usuario actual y de su grupo principal.
- Cada dígito es la suma de **4 (leer)**, **2 (escribir)** y **1 (ejecutar / entrar a la carpeta)**.
- **Regla de protección** (`Permisos.tiene`): root siempre puede; si el usuario es el dueño se usa el primer dígito; si pertenece al grupo del archivo, el segundo; si no, no tiene permisos.
- Para llegar a una ruta hay que poder **entrar (1)** a cada carpeta del camino.
- Crear, borrar o mover dentro de una carpeta requiere **escribir y entrar (2+1)** en ella.

---

## Tabla de archivos abiertos

Sigue el modelo de dos niveles de Silberschatz (14.2):

| Tabla | Dónde | Guarda |
|---|---|---|
| **Del sistema** (`OpenFileTable`) | Una para todo el disco | Cuántas veces está abierto cada i-nodo |
| **De la terminal** (`TablaArchivosTerminal`) | Una por terminal | Descriptor, i-nodo, ruta y hora de apertura |

- `cat` abre y cierra el archivo; `less` lo mantiene abierto hasta salir con `q`; `note` lo mantiene abierto mientras se edita.
- `viewFilesOpen` muestra el **total del sistema** y la lista de **los abiertos en la terminal actual**.
- `viewFCB` muestra el estado **Abierto (N veces)** o **Cerrado**.
- No se puede borrar un archivo mientras está abierto en alguna terminal.

---

## Editor note

```
root@miFS: note notas.txt
```

- Si el archivo no existe, se crea al guardar (requiere escribir en la carpeta).
- Si existe, se necesita permiso de **lectura**. Sin permiso de **escritura** se abre en **solo lectura**.
- Las líneas que se escriben se agregan al final. Comandos: `:p` mostrar, `:a texto` agregar, `:i n texto` insertar, `:e n texto` reemplazar, `:d n` borrar, `:h` ayuda.
- Para salir: **Ctrl+X** y Enter (también `:x` o `^X`). Si hubo cambios pregunta `Guardar cambios? (s/n)`.

---

## Varias terminales

`newterm` abre una ventana nueva conectada al mismo disco. En ella se inicia sesión
con cualquier usuario y se trabaja de forma independiente: cada terminal tiene su
usuario, su carpeta actual y su tabla de archivos abiertos, y todas comparten el
disco, los usuarios y la tabla de archivos abiertos del sistema.

- La terminal principal es la que abrió el disco; las demás se conectan a ella por un socket local.
- `exit` en una terminal extra cierra solo esa terminal. `exit` en la principal cierra todas y el disco.
- En Windows la ventana se abre sola. En otros sistemas se muestra el comando para abrirla en otra consola.

---

## Comandos

| Comando | Uso | Qué hace |
|---|---|---|
| `format` | `format` | Crea el disco virtual y el usuario root (ver arriba) |
| `exit` | `exit` | Cierra la terminal (y el disco si es la principal) |
| `useradd` | `useradd usuario [grupo]` | Pide nombre completo y contraseña con confirmación; crea `/user/usuario` (solo root) |
| `groupadd` | `groupadd grupo` | Crea un grupo (solo root) |
| `passwd` | `passwd [usuario]` | Cambia la contraseña propia, o la de otro si es root |
| `su` | `su [usuario]` | Cambia de usuario; sin usuario cambia a root. Pide la contraseña |
| `whoami` | `whoami` | Muestra el usuario y su nombre completo |
| `pwd` | `pwd` | Muestra la ruta actual |
| `mkdir` | `mkdir nombre [nombre2 ...]` | Crea una o varias carpetas |
| `rm` | `rm [-R] ruta \| patrón ...` | Borra archivos o carpetas; `-R` borra recursivamente; acepta `*` y `?` (`rm *.txt`) |
| `mv` | `mv origen destino` | Mueve a otra carpeta o renombra |
| `ls` | `ls [-R] [ruta]` | Lista con tipo `[DIR]` / `[ARCHIVO]`, permisos, dueño y grupo; `-R` recursivo |
| `clear` | `clear` | Limpia la pantalla |
| `cd` | `cd ruta` / `cd ..` | Cambia de carpeta |
| `whereis` | `whereis nombre [carpeta]` | Busca el archivo desde la carpeta actual (o la indicada) y muestra sus rutas, aunque no sea del usuario |
| `ln` | `ln archivo ruta_enlace` | Crea un enlace duro; requiere permiso de lectura sobre el archivo |
| `touch` | `touch nombre` | Crea un archivo vacío |
| `cat` | `cat archivo` | Muestra el contenido (abre y cierra el archivo) |
| `less` | `less archivo` | Muestra el contenido por páginas de 20 líneas; se sale con `q` |
| `chown` | `chown [-R] usuario ruta` | Cambia el dueño (solo root) |
| `chgrp` | `chgrp [-R] grupo ruta` | Cambia el grupo (dueño o root) |
| `chmod` | `chmod 75 ruta` | Cambia los permisos (dueño o root) |
| `viewFilesOpen` | `viewFilesOpen` | Total de archivos abiertos y los de la terminal actual |
| `viewFCB` | `viewFCB archivo` | Muestra el i-nodo: nombre, ruta, dueño, grupo, permisos, fechas, tamaño, enlaces, estado y bloques |
| `infoFS` | `infoFS` | Nombre, tamaño, espacio utilizado y disponible, bloques, i-nodos y zonas del disco |
| `note` | `note archivo` | Editor de texto |
| `newterm` | `newterm` | Abre otra terminal sobre el mismo disco |

`viewFileOpen` (como aparece en el ejemplo del enunciado) también funciona.

---

## Colores en la terminal

Los mensajes usan colores para distinguir de un vistazo qué pasó. Los imprime la
clase `utils.Mensajes` con códigos ANSI (`utils.ConsoleColors`).

| Qué | Color | Ejemplo |
|---|---|---|
| Errores | 🔴 rojo | `Comando no reconocido`, `ls: Permiso denegado`, `cd: No existe la ruta`, `chmod: los permisos deben ser...` |
| Éxitos | 🟢 verde | `Disco formateado correctamente.`, `Archivo creado`, `Usuario creado`, `Permisos actualizados`, `Cambios guardados`, `Disco abierto` |
| Avisos | 🟡 amarillo | Todos los `Uso: ...`, `Formateo cancelado.`, `No se guardaron cambios` |
| Prompt de root | 🔴 rojo en negrita | `root@miFS:`, para que se note que se trabaja como administrador |
| Prompt de otros usuarios | 🟢 verde en negrita | `ana@miFS:` |
| Carpetas en `ls` | 🔵 azul | `[DIR] rwxr-x root root docs` |
| Archivos en `ls` | color normal | `[ARCHIVO] rw-r-- root root a.txt` |
| Títulos de `ls -R` | negrita | `/root/docs:` |

El contenido de los archivos (`cat`, `less`, `note`) y los datos de `infoFS` y
`viewFCB` se muestran en el color normal de la terminal.

---

## Protección y seguridad (estrategia)

1. **Permisos en cada comando**: se revisan el camino completo y el permiso sobre el archivo o la carpeta antes de leer o modificar.
2. **Contraseñas protegidas**: hash PBKDF2 con sal; en la terminal principal se escriben sin mostrarse en pantalla.
3. **Acciones de administrador**: `useradd`, `groupadd`, `chown` y cambiar la contraseña de otro usuario solo los puede hacer root.
4. **Entradas reservadas**: no se pueden borrar `/`, `/.usuarios`, las carpetas HOME, la carpeta actual ni sus padres.
5. **Archivos abiertos**: no se borra un archivo abierto en alguna terminal.
6. **Disco bloqueado**: el archivo `.fs` se abre con un bloqueo, así que otro programa no lo puede abrir al mismo tiempo; las terminales extra pasan por la principal.
7. **Disco validado**: al abrirlo se comprueban el número mágico y la distribución de las zonas.
8. **Escrituras seguras**: al escribir un archivo se reservan los bloques nuevos antes de liberar los anteriores; si algo falla, el i-nodo queda como estaba.

---

## Ejemplo de sesión

```
>> format
Nombre del archivo del disco [miDiscoDuro.fs]:
Nombre del sistema de archivos [miFS]:
Tamano del disco en MB (1-512) [10]:
Tamano de bloque en bytes (512, 1024, 2048 o 4096) [1024]:
Contrasena de root:
Confirmar contrasena de root:
Disco formateado correctamente.
  Estrategia:           Indexada (i-nodos: 10 punteros directos + 1 indirecto)
  Total de bloques:     10240
  Total de i-nodos:     2560
root@miFS: mkdir docs
root@miFS: touch docs/hola.txt
Archivo creado
root@miFS: ls -R
/root:
[DIR]      rwxr-x  root     root     docs
/root/docs:
[ARCHIVO]  rw-r--  root     root     hola.txt
root@miFS: infoFS
Nombre del FileSystem: miFS
Tamano:                10.00 MB (10485760 bytes)
Espacio utilizado:     0.32 MB (335872 bytes)  3.2%
Disponible:            9.68 MB (10149888 bytes)  96.8%
```

---

## Distribución del trabajo

| Integrante | Partes |
|---|---|
| **Poll Garro** | Estructura base del proyecto, superbloque y disco virtual, terminal, `exit`, `clear`, `format`, permisos (`chmod`, `chown`, `chgrp` y revisión de permisos en los comandos), editor `note`, `infoFS`, `viewFCB` y terminales múltiples (`newterm`) |
| **Quiriat Araya** | Mapa de bits, tabla de i-nodos, asignación indexada de bloques, directorios y rutas (`cd`, `pwd`, `mkdir`, `ls`, `touch`), usuarios y grupos (`useradd`, `groupadd`, `passwd`, `su`, `whoami`, root al formatear) y operaciones de archivos (`mv`, `rm`, `whereis`, `ln`, `cat`, `less`, tabla de archivos abiertos) |
