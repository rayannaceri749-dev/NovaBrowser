# Nova Browser

Navegador Android nativo creado con Kotlin, Jetpack Compose y Android System WebView.

## Diseño acordado

- Barra de pestañas horizontal en la parte superior.
- Contador de pestañas con número dentro de un icono cuadrado.
- Página de inicio minimalista con Google.
- Barra de dirección flotante Liquid Glass en la zona inferior.
- Barra clásica: atrás, adelante, nueva pestaña, marcador y menú.
- Menú flotante translúcido y animaciones Liquid Motion.
- Búsqueda expandible a pantalla completa con sugerencias del historial.
- Selector de pestañas en cuadrícula con capturas previas.
- Color de acento adaptativo: prioriza `meta name="theme-color"` y estima el color dominante de fondos visibles si no existe.
- Modo incógnito con interfaz oscura, actividad en proceso separado y sin guardar historial ni marcadores.
- Historial y marcadores locales; descargas normales mediante Android DownloadManager.

## Tecnologías

- Kotlin
- Jetpack Compose / Material 3
- Android System WebView (Chromium proporcionado por el dispositivo)
- Android DownloadManager

La interfaz nativa no está hecha en HTML. El motor WebView muestra el contenido web habitual de las páginas.

## Compilación

Requisitos configurados en este proyecto:
- JDK 17
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Gradle 9.6.0
- Android Gradle Plugin 9.4.1
- Kotlin 2.5.0

En Windows, instala Android Studio y los componentes de SDK indicados. Ejecuta `build-local.bat` desde la carpeta del proyecto.

## Integración continua

El workflow `.github/workflows/android.yml` ejecuta las pruebas unitarias, compila el APK de depuración y publica `NovaBrowser-debug-apk` como artefacto de GitHub Actions.

Salida esperada: `app/build/outputs/apk/debug/app-debug.apk`.

## Alcance de esta primera versión

Es una primera base funcional de desarrollo, no una versión final publicada. El aspecto Liquid Glass se compone de capas translúcidas, degradados, reflejos, bordes y sombras. La detección del color de una página depende de lo que esta exponga en su DOM; páginas con vídeo, fondos complejos o contenido protegido pueden producir una aproximación.

## Privacidad

- Historial y marcadores guardados en preferencias privadas de la app.
- El modo incógnito usa un proceso/perfil WebView separado en Android 9 o superior.
- Al cerrar la ventana privada, Nova Browser limpia cookies y datos web de ese perfil.
- Las descargas están desactivadas en modo incógnito en esta versión.
