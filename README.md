# Project Search Sidebar para WebStorm

Busca texto en los archivos de tu proyecto desde el panel **Project Search**, en la barra lateral izquierda de WebStorm. Los resultados se agrupan por archivo y muestran su ruta, el número de línea y un fragmento de texto. Al elegir una coincidencia, WebStorm abre el archivo en esa posición.

## Antes de empezar

El ZIP admite compilaciones de WebStorm desde **WS-261.22158.274** (WebStorm 2026.1) hasta **WS-263.7307.348** (WebStorm 2026.3.0.1), ambas incluidas. Consulta el número de compilación en **WebStorm → About WebStorm** en macOS o en **Help → About** en Windows y Linux.

### Compatibilidad comprobada

La tabla corresponde a **WebStorm 2026.3.0.1 (WS-263.7307.348)** y al ZIP `webstorm-search-sidebar-0.1.0.zip` evaluado el 1 de diciembre de 2026.

SHA-256 del ZIP evaluado: `c4339562632f4f5d0565eccc2006f13314149005e6e97d7e4be9f38b4f144750`.

| Sistema | Arquitectura | Instalador oficial | Resultado |
| --- | --- | --- | --- |
| macOS | x64 (Intel) | [DMG x64](https://download.jetbrains.com/webstorm/WebStorm-2026.3.0.1.dmg) | Prueba omitida a petición del solicitante. |
| macOS | ARM64 (Apple Silicon) | [DMG ARM64](https://download.jetbrains.com/webstorm/WebStorm-2026.3.0.1-aarch64.dmg) | Prueba omitida a petición del solicitante. |
| Windows | x64 | [EXE x64](https://download.jetbrains.com/webstorm/WebStorm-2026.3.0.1.exe) | Pendiente por falta de un entorno Windows x64. |
| Windows | ARM64 | [EXE ARM64](https://download.jetbrains.com/webstorm/WebStorm-2026.3.0.1-aarch64.exe) | Pendiente por falta de un entorno Windows ARM64. |
| Linux | x64 | [tar.gz x64](https://download.jetbrains.com/webstorm/WebStorm-2026.3.0.1.tar.gz) | Verificado en Ubuntu 26.04.1 LTS con X11 y Java 25.0.4.1 incluido en WebStorm. [Pruebas](#pruebas-de-webstorm-2026301-en-linux-x64). |
| Linux | ARM64 | [tar.gz ARM64](https://download.jetbrains.com/webstorm/WebStorm-2026.3.0.1-aarch64.tar.gz) | Pendiente por falta de un entorno Linux ARM64. |

En macOS, consulta ** → Acerca de este Mac** para identificar el procesador. En Windows, consulta **Configuración → Sistema → Acerca de → Tipo de sistema**. [Guía de instalación de WebStorm para los tres sistemas](https://www.jetbrains.com/help/webstorm/installation-guide.html).

### Otras compilaciones probadas en Linux x64

El mismo ZIP pasó Plugin Verifier 1.411, la instalación desde disco, el reinicio, la búsqueda literal agrupada, el salto a línea y la búsqueda inmediata desde una selección en Ubuntu 26.04.1 LTS con X11.

| WebStorm | Compilación | Java incluido | Evidencia |
| --- | --- | --- | --- |
| 2026.1 | WS-261.22158.274 | 25.0.2 | [Instalación](docs/compatibility/first261-zip.png) · [Habilitado](docs/compatibility/first261-enabled.png) · [Navegación](docs/compatibility/first261-navigation.png) · [Atajo](docs/compatibility/first261-shortcut.png) |
| 2026.1.1 | WS-261.23567.141 | 25.0.2 | Build 2116 registró `PASS` tras instalar desde disco, reiniciar, buscar desde la selección y abrir las líneas 3 y 1 (salida `item_76` y `item_79`). |
| 2026.1.5.2 | WS-261.27258.174 | 25.0.4.1 | [Instalación](docs/compatibility/latest261-zip.png) · [Habilitado](docs/compatibility/latest261-enabled.png) · [Navegación](docs/compatibility/latest261-navigation.png) · [Atajo](docs/compatibility/latest261-shortcut.png) |
| 2026.2 | WS-262.8665.259 | 25.0.3 | [Instalación](docs/compatibility/ref262-zip.png) · [Habilitado](docs/compatibility/ref262-enabled.png) · [Navegación](docs/compatibility/ref262-navigation.png) · [Atajo](docs/compatibility/ref262-shortcut.png) |
| 2026.2.5.1 | WS-262.12573.63 | 25.0.4.1 | [Instalación](docs/compatibility/ws-262-linux-x64-menu.png) · [Habilitado](docs/compatibility/ws-262-linux-x64-enabled.png) · [Navegación](docs/compatibility/ws-262-linux-x64-navigation.png) · [Atajo](docs/compatibility/ws-262-linux-x64-shortcut.png) |
| 2026.3 | WS-263.7307.202 | 25.0.4.1 | [Instalación](docs/compatibility/ws-263-202-linux-x64-menu.png) · [Habilitado](docs/compatibility/ws-263-202-linux-x64-enabled.png) · [Navegación](docs/compatibility/ws-263-202-linux-x64-navigation.png) · [Atajo](docs/compatibility/ws-263-202-linux-x64-shortcut.png) |

Para la regresión del extremo inferior de R2 y O3, el viajero aprobó en el registro de la tarea sustituir la prueba en **WS-262.7307.346** por la misma verificación en **WS-262.8665.259**, la estable más cercana disponible. Esa referencia y **WS-262.12573.63** pasaron Plugin Verifier y el flujo de instalación y uso. **WS-262.7307.346** sigue admitida por el descriptor y su prueba directa queda pendiente porque su distribución exacta no estaba disponible en los entornos consultados ni en el [catálogo de JetBrains](https://data.services.jetbrains.com/products/releases?code=WS).

### Compilaciones con verificación binaria y pruebas de uso pendientes

Plugin Verifier 1.411 devolvió `Compatible` en las 18 distribuciones estables de Linux x64 de las ramas 261 a 263 incluidas en el catálogo al 1 de diciembre de 2026. [Resultados de Plugin Verifier](docs/compatibility/plugin-verifier-linux-x64.txt) · [Catálogo de JetBrains](https://data.services.jetbrains.com/products/releases?code=WS&type=release).

De esas 18 compilaciones, siete tienen evidencia completa de instalación y uso. Build 2116 registró intentos de instalación gráfica incompletos en WebStorm 2026.1.2 y 2026.1.3. El selector de archivos varió entre versiones y hubo que adaptar la automatización. El registro menciona que un reintento en 2026.1.3 pasó tras ese ajuste. La ejecución se interrumpió antes de conservar el resultado detallado del reintento y de evaluar las nueve compilaciones restantes del lote.

El Java indicado procede de `jbr/release` de cada distribución de Linux x64. Los ZIP oficiales de Windows x64 de las ramas 261 y 262 también incluyen Java 25.

| WebStorm | Compilación | Java incluido en Linux x64 | Prueba de instalación y uso |
| --- | --- | --- | --- |
| 2026.1.2 | WS-261.24374.125 | 25.0.2 | Instalación gráfica incompleta. |
| 2026.1.3 | WS-261.25134.101 | 25.0.3 | Instalación gráfica incompleta en los intentos registrados. Reintento sin resultado detallado. |
| 2026.1.4 | WS-261.26222.58 | 25.0.3 | Pendiente por interrupción. |
| 2026.1.5 | WS-261.27258.45 | 25.0.4 | Pendiente por interrupción. |
| 2026.1.5.1 | WS-261.27258.138 | 25.0.4.1 | Pendiente por interrupción. |
| 2026.2.0.1 | WS-262.8665.341 | 25.0.3 | Pendiente por interrupción. |
| 2026.2.1 | WS-262.9437.145 | 25.0.3 | Pendiente por interrupción. |
| 2026.2.2 | WS-262.10315.144 | 25.0.4 | Pendiente por interrupción. |
| 2026.2.3 | WS-262.10968.77 | 25.0.4 | Pendiente por interrupción. |
| 2026.2.4 | WS-262.11879.105 | 25.0.4.1 | Pendiente por interrupción. |
| 2026.2.5 | WS-262.12573.27 | 25.0.4.1 | Pendiente por interrupción. |

Si ya tienes el ZIP del plugin, ve directamente a [Instalar el plugin](#instalar-el-plugin). El JDK 25 y el código fuente solo hacen falta para generar el ZIP.

## Generar el ZIP

1. Instala el **JDK 25** para tu equipo:
   - En **macOS**, descarga el `.pkg` de [Temurin JDK 25](https://adoptium.net/temurin/releases/?version=25) para `aarch64` (Apple Silicon) o `x64` (Intel).
   - En **Windows x64**, descarga el `.msi` de [Temurin JDK 25](https://adoptium.net/temurin/releases/?version=25). Abre el instalador y activa **Set JAVA_HOME variable**.
   - En **Windows ARM64**, descarga el `.msi` para **Windows AArch64 / ARM64** de la sección **OpenJDK 25** de [Microsoft Build of OpenJDK](https://learn.microsoft.com/en-us/java/openjdk/download#openjdk-25).
   - En **Linux**, descarga el JDK 25 de [Temurin](https://adoptium.net/temurin/releases/?version=25) para `x64` o `aarch64`.
2. Obtén el código fuente desde la [página del repositorio](https://github.com/AlexP953/search-plugin-webstorm). En GitHub puedes elegir **Code → Download ZIP** y extraerlo. Si ya tienes Git, también puedes ejecutar `git clone https://github.com/AlexP953/search-plugin-webstorm.git`.
3. Localiza la carpeta que contiene `build.gradle.kts`, `gradlew` y `gradlew.bat`. Los comandos de ejemplo usan la ruta de una copia clonada en **Descargas**. Si usaste **Download ZIP**, la carpeta extraída suele llamarse `search-plugin-webstorm-main`. Sustituye la ruta del ejemplo por la de tu carpeta.

El repositorio incluye el [Gradle Wrapper](https://docs.gradle.org/current/userguide/gradle_wrapper.html). La primera compilación necesita conexión a internet para descargar Gradle, el SDK de WebStorm y las dependencias. Puede tardar varios minutos.

### macOS

Abre **Terminal**. Entra en la carpeta del repositorio, configura `JAVA_HOME` para la sesión actual y comprueba la versión del compilador:

```sh
cd "$HOME/Downloads/search-plugin-webstorm"
export JAVA_HOME="$(/usr/libexec/java_home -v 25)"
"$JAVA_HOME/bin/javac" -version
```

Cuando veas una versión que empiece por `javac 25`, ejecuta:

```sh
./gradlew clean check buildPlugin verifyPluginStructure
```

Gradle compila el plugin, ejecuta las pruebas y comprueba la estructura del paquete. Cuando veas `BUILD SUCCESSFUL`, abre la carpeta de salida en Finder:

```sh
open build/distributions
```

### Windows

Abre una ventana nueva de **PowerShell** tras instalar el JDK. Entra en la carpeta del repositorio:

```powershell
Set-Location "$HOME\Downloads\search-plugin-webstorm"
$env:JAVA_HOME
```

Si `JAVA_HOME` está vacío o apunta a otra versión de Java, busca en el Explorador la carpeta donde instalaste el JDK 25. Con Temurin suele estar dentro de `C:\Program Files\Eclipse Adoptium`. Copia la ruta de la carpeta que contiene `bin\javac.exe` y sustituye el texto del ejemplo:

```powershell
$env:JAVA_HOME = 'C:\ruta\al\JDK-25'
```

Comprueba la versión del compilador:

```powershell
& "$env:JAVA_HOME\bin\javac.exe" -version
```

Cuando veas una versión que empiece por `javac 25`, ejecuta:

```powershell
.\gradlew.bat clean check buildPlugin verifyPluginStructure
```

Cuando veas `BUILD SUCCESSFUL`, abre la carpeta de salida en el Explorador:

```powershell
Invoke-Item .\build\distributions
```

### Linux

Abre una terminal en la carpeta del repositorio. Usa la ruta del JDK 25 instalado como valor de `JAVA_HOME`.

```sh
export JAVA_HOME=/ruta/al/jdk-25
"$JAVA_HOME/bin/javac" -version
./gradlew clean check buildPlugin verifyPluginStructure
```

Cuando veas `BUILD SUCCESSFUL`, encontrarás **`webstorm-search-sidebar-0.1.0.zip`** en **`build/distributions`**. Conserva el ZIP comprimido para seleccionarlo en WebStorm. La ruta de salida es la misma en macOS, Windows y Linux.

## Instalar el plugin

1. Abre WebStorm. En **macOS**, entra en **WebStorm → Settings…**. En **Windows** y **Linux**, entra en **File → Settings…**.
2. Selecciona **Plugins** y pulsa el engranaje de esa pantalla.
3. Elige **Install Plugin from Disk…** y selecciona `webstorm-search-sidebar-0.1.0.zip`. Si generaste el paquete, búscalo en la carpeta `build/distributions` del repositorio.
4. Confirma con **OK**, aplica los cambios y reinicia WebStorm si te lo pide.
5. Comprueba que **Project Search Sidebar** aparece habilitado en **Settings → Plugins → Installed**.

Si generaste el paquete, selecciona el ZIP de `build/distributions` que dejó la compilación del código actualizado al mostrar `BUILD SUCCESSFUL`. Su SHA-256 puede variar porque el manifiesto incorpora el sistema y el JDK usados para generarlo.

Para identificar el ZIP evaluado en **Compatibilidad comprobada**, compara su SHA-256 con el publicado en esa sección. Desde la carpeta donde está el ZIP, usa el comando de tu sistema.

| Sistema | Comando |
| --- | --- |
| macOS | `shasum -a 256 webstorm-search-sidebar-0.1.0.zip` |
| Linux | `sha256sum webstorm-search-sidebar-0.1.0.zip` |
| Windows (PowerShell) | `Get-FileHash -Algorithm SHA256 .\webstorm-search-sidebar-0.1.0.zip` |

[Instrucciones de JetBrains para instalar plugins desde disco](https://www.jetbrains.com/help/webstorm/managing-plugins.html#install_plugin_from_disk).

## Primera búsqueda

1. Abre un proyecto con **File → Open…** y selecciona la carpeta que contiene sus archivos.
2. Pulsa **Project Search** en la barra izquierda. También puedes abrirlo desde **View → Tool Windows → Project Search**.
3. Escribe el texto que quieres encontrar en **Search project files** y pulsa **Intro**.
4. Despliega un grupo de resultados para ver las coincidencias de ese archivo. Haz clic en una coincidencia, o selecciónala y pulsa **Intro**, para saltar a su posición en el editor.
5. Para limpiar los resultados, vacía el campo de búsqueda y pulsa **Intro**.

La búsqueda abarca el contenido del proyecto, incluidos archivos cerrados. Interpreta los caracteres de forma literal y pasa por alto las diferencias entre mayúsculas y minúsculas. Omite las carpetas excluidas del proyecto. El mensaje **Partial results** indica que hay más de 1.000 coincidencias. Añade texto a la consulta para acotarla.

### Buscar desde el editor

| Sistema | Atajo predeterminado |
| --- | --- |
| macOS | **⌘ + Mayús + F** |
| Windows | **Ctrl + Mayús + F** |
| Linux | **Ctrl + Mayús + F** |

Selecciona texto en el editor y pulsa el atajo para buscarlo de inmediato en el panel. Con el cursor en el editor y sin selección, el atajo abre el panel y deja el foco en el campo de búsqueda. Escribe una consulta y pulsa **Intro** para buscarla.

Si quieres abrir la búsqueda nativa de WebStorm, usa **Edit → Find → Find in Files**.

### Probar con un ejemplo

1. Abre una carpeta vacía como proyecto y crea `uno/ejemplo.txt` con estas tres líneas:

   ```text
   A.B primera
   axb
   a.b tercera
   ```

2. Crea `dos/ejemplo.txt` con una línea que diga `a.b otro archivo`. Guarda ambos archivos y cierra `dos/ejemplo.txt` en el editor.
3. Busca `a.b` en **Project Search**. Verás tres coincidencias repartidas entre dos rutas. La línea con `axb` queda fuera de los resultados.
4. Abre la tercera línea de `uno/ejemplo.txt` y luego el resultado de `dos/ejemplo.txt`. Comprueba que el editor salta a la línea indicada en cada archivo.

## Solución de problemas

| Qué ves | Qué comprobar |
| --- | --- |
| Gradle indica que `JAVA_HOME` no está configurado o que la ruta es incorrecta. | Configura la ruta de la carpeta del JDK 25 y comprueba `javac -version` con el comando de tu sistema. |
| La terminal no encuentra `gradlew` o `gradlew.bat`. | Abre la carpeta extraída o clonada que contiene `build.gradle.kts`. En macOS, si ves `Permission denied`, ejecuta `chmod +x gradlew` y repite la compilación. |
| No encuentras el ZIP. | Confirma que Gradle termina con `BUILD SUCCESSFUL` y revisa `build/distributions` dentro del repositorio. Si falla una descarga, comprueba la conexión y repite el comando. |
| WebStorm indica que el plugin es incompatible. | Comprueba que la compilación en **About** esté entre **WS-261.22158.274** y **WS-263.7307.348**. Selecciona `webstorm-search-sidebar-0.1.0.zip` generado con el código actualizado. Si WebStorm sigue mostrando el aviso para la copia anterior, desinstálala en **Settings → Plugins** y vuelve a instalar el ZIP actualizado. |
| **Project Search** no aparece. | Abre un proyecto, comprueba que el plugin está habilitado y busca el panel en **View → Tool Windows**. |
| El atajo abre otra acción. | Pulsa primero dentro del editor. En **Settings → Keymap**, busca **Open Project Search Sidebar** y revisa si el mapa activo usa otra combinación o hay una reasignación. |
| Esperabas ver una coincidencia. | Comprueba que el archivo pertenece al proyecto y que su carpeta no está excluida. El mensaje **Large files skipped** indica que la búsqueda omitió archivos grandes. Si el archivo cambió tras la búsqueda, vuelve a buscar para actualizar los resultados. |

## Pruebas para desarrollo

### Pruebas de WebStorm 2026.3.0.1 en Linux x64

- Plugin Verifier 1.411 devolvió `Compatible` para el ZIP en WS-263.7307.348.
- WebStorm aceptó el ZIP desde el menú de plugins y lo mostró habilitado tras reiniciar. [Menú de instalación](docs/compatibility/ws-263-linux-x64-menu.png) · [Plugin habilitado](docs/compatibility/ws-263-linux-x64-enabled.png).
- La consulta literal `a.b` encontró tres coincidencias agrupadas en dos archivos, uno abierto y otro cerrado. Seleccionar una coincidencia llevó el editor a la línea tres y otro resultado abrió el archivo cerrado en la línea uno. [Salto a línea](docs/compatibility/ws-263-linux-x64-navigation.png) · [Archivo abierto desde el resultado](docs/compatibility/ws-263-linux-x64-closed-file.png).
- Con `a.b` seleccionado en el editor, **Ctrl + Mayús + F** abrió el panel y devolvió las tres coincidencias sin pulsar Intro. [Búsqueda desde la selección](docs/compatibility/ws-263-linux-x64-shortcut.png).

### Ejecutar las pruebas

Para probar cambios en un perfil de desarrollo de WebStorm, ejecuta `./gradlew runIde` en macOS o Linux, o `.\gradlew.bat runIde` en PowerShell.

La prueba gráfica automatizada del atajo usa WebStorm 2026.2.5.1 (WS-262.12573.63) en Linux con X11. Con el ZIP generado y el JDK 25 configurado en `JAVA_HOME`, ejecuta:

```sh
scripts/test-shortcut-ui.sh /ruta/a/WebStorm build/distributions/webstorm-search-sidebar-0.1.0.zip
```

La prueba abre un perfil temporal de WebStorm y envía pulsaciones reales. Deja libre la pantalla mientras se ejecuta. Si el perfil necesita una licencia, configura `WEBSTORM_TEST_LICENSE` con la ruta a un archivo de licencia válido.
