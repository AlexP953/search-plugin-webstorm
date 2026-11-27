# Project Search Sidebar para WebStorm

Busca texto literal en el ámbito **Project** de WebStorm desde la barra lateral izquierda. El panel agrupa las coincidencias por archivo y muestra la ruta, la línea y un fragmento. La búsqueda distingue archivos con el mismo nombre por su ruta y encuentra texto sin distinguir mayúsculas de minúsculas.

El panel muestra hasta 1.000 coincidencias. Si encuentra más, indica que los resultados son parciales. Usa una consulta más específica para acotar la búsqueda.

## Generar el ZIP

La instalación desde disco, la búsqueda y la navegación se verificaron en **WebStorm 2026.2.5.1** (compilación **WS-262.12573.63**). Para compilar necesitas un **JDK 25**. Configura `JAVA_HOME` con la ruta de ese JDK.

Desde el directorio del repositorio, ejecuta en macOS o Linux:

```sh
./gradlew clean check buildPlugin verifyPluginStructure
```

En Windows, ejecuta en PowerShell:

```powershell
.\gradlew.bat clean check buildPlugin verifyPluginStructure
```

El Wrapper descarga Gradle y el SDK de WebStorm la primera vez. El paquete queda en `build/distributions/webstorm-search-sidebar-0.1.0.zip`.

## Instalar y probar en local

1. Abre WebStorm 2026.2.5.1 y entra en **Settings → Plugins**.
2. Pulsa el engranaje y elige **Install Plugin from Disk…**.
3. Selecciona el ZIP, aplica los cambios y reinicia WebStorm si te lo pide.
4. Abre un proyecto y pulsa **Project Search** en la barra izquierda.
5. Escribe el texto en el campo y pulsa **Intro**. Pulsa una coincidencia o selecciónala y pulsa **Intro** para abrirla en el editor.

Desde el editor, pulsa **⌘+Mayús+F** en macOS o **Ctrl+Mayús+F** en Windows y Linux para buscar de inmediato el texto seleccionado en **Project Search**. Sin selección, el atajo abre el panel y deja el campo listo para escribir. Pulsa **Intro** para buscar lo que escribas.

La búsqueda nativa de WebStorm sigue disponible en **Edit → Find → Find in Files**.

Para comprobar el flujo, pon `A.B` y `a.b` en líneas distintas de un archivo y `axb` en otra línea. Pon `a.b` en un archivo de otra carpeta y déjalo cerrado. Al buscar `a.b`, verás dos grupos y tres coincidencias. Abre dos resultados para comprobar que el cursor cambia de línea. Vacía el campo y pulsa **Intro** para borrar los resultados.

Para probar cambios durante el desarrollo, `./gradlew runIde` abre WebStorm con un perfil de desarrollo que carga el plugin.

### Prueba gráfica automatizada del atajo

Con el ZIP generado, ejecuta la prueba en Linux con una sesión X11 y el JDK 25 configurado en `JAVA_HOME`.

```sh
scripts/test-shortcut-ui.sh /ruta/a/WebStorm build/distributions/webstorm-search-sidebar-0.1.0.zip
```

La prueba abre un perfil temporal de WebStorm y envía pulsaciones reales, así que deja libre la pantalla mientras se ejecuta. Si el perfil necesita una licencia, configura `WEBSTORM_TEST_LICENSE` con la ruta a un archivo de licencia válido.
