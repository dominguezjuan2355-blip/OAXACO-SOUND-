# OAXACO SOUND

Aplicación Android de audio para escuchar archivos locales con controles de sonido y una interfaz oscura estilo Liquid Glass.

## Versión 0.3.0
- Reproductor con selección múltiple de archivos.
- Cola de reproducción automática.
- Anterior / siguiente, pausa, reanudar, detener y barra de búsqueda.
- Control del volumen multimedia del teléfono y acceso de un toque al máximo permitido por Android.
- Refuerzo digital de hasta +12 dB mediante LoudnessEnhancer cuando está disponible.
- Bass Boost, ecualizador de 5 bandas y Virtualizer cuando el dispositivo los expone.
- Presets: Sub/Bass, Voz, Pop, Espacial y Plano.
- Balance estéreo izquierda/derecha.
- Temporizador para pausar la reproducción en 15, 30 o 60 minutos.
- Guarda ecualización, graves, Boost, balance y preset entre sesiones.
- Detección informativa de la salida de audio activa, incluida Bluetooth.
- Compilación automática del APK debug en GitHub Actions.

## Límites de audio
El control **Boost** procesa el audio del reproductor integrado. No modifica el volumen de otras aplicaciones. Android, el fabricante, el códec Bluetooth y la bocina pueden limitar el refuerzo disponible. Más ganancia digital no crea potencia física adicional y puede causar distorsión; comienza bajo y aumenta poco a poco.

Los efectos Android son opcionales: el teléfono o la ruta Bluetooth pueden no exponerlos. La app informa si no están disponibles y no promete compatibilidad universal.

## Compilar
El workflow **Android APK** compila el proyecto al hacer push a `main`. Descarga el artefacto `OAXACO-SOUND-debug-apk` en la pestaña Actions de GitHub.

## Requisitos
- Android 8.0 o posterior (API 26+).
- No requiere root.
- No necesita permisos de almacenamiento: el usuario selecciona archivos mediante el selector de documentos de Android.

## Automatización
Las compilaciones de APK se ejecutan en GitHub Actions. Cuando se suben cambios nuevos a `main`, las compilaciones antiguas se cancelan para priorizar el código más reciente.
