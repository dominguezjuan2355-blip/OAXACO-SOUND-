# OAXACO SOUND

Aplicación Android de audio para escuchar archivos locales con controles de sonido y una interfaz oscura estilo Liquid Glass.

## Primera versión
- Reproductor integrado con selector de archivos de audio.
- Control del volumen multimedia del teléfono.
- Refuerzo digital de volumen mediante Android LoudnessEnhancer cuando el dispositivo lo admite.
- Bass Boost, ecualizador de 5 bandas y Virtualizer cuando los efectos están disponibles.
- Detección informativa de la salida de audio activa (incluida Bluetooth).
- Compilación automática del APK debug en GitHub Actions.

## Importante sobre el volumen
El control **Boost** procesa el audio del reproductor integrado. No modifica el volumen de otras aplicaciones. Android, el fabricante, el códec Bluetooth y la bocina pueden limitar el refuerzo disponible. Más ganancia digital no crea potencia física adicional y puede causar distorsión; comienza bajo y aumenta poco a poco.

Los efectos Android son opcionales: el teléfono o la ruta Bluetooth pueden no exponerlos. La app informa si no están disponibles y no promete compatibilidad universal.

## Compilar
El workflow **Android APK** compila el proyecto al hacer push a `main`. Descarga el artefacto `OAXACO-SOUND-debug-apk` en la pestaña Actions de GitHub.

## Requisitos
- Android 8.0 o posterior (API 26+).
- No requiere root.
- No necesita permisos de almacenamiento: el usuario selecciona cada archivo con el selector de documentos de Android.
