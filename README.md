# OAXACO SOUND

Aplicación Android de audio con interfaz Liquid Glass, ecualización global experimental y perfil específico para el bafle Mitzu MSA-9012.

## Versión 0.5.0

- **Modo global experimental:** intenta aplicar procesamiento a la salida multimedia de Android para usar YouTube Music y otras apps compatibles.
- **Servicio persistente gratuito:** mantiene el motor activo al cambiar de aplicación y con la pantalla apagada, mostrando una notificación permanente con opción para detenerlo.
- **Perfil MSA-9012:** recorte moderado de subgrave y graves, margen de entrada y limitador de picos.
- Ecualizador de cinco bandas con límites conservadores en el modo global.
- Reproductor local opcional con lista, cola, pausa, búsqueda y controles de reproducción.
- Guarda ecualización, graves, Boost, balance, mezcla, repetición y preset entre sesiones.
- Compilación automática del APK debug en GitHub Actions.

## Importante: compatibilidad del modo global

El modo global usa `DynamicsProcessing` sobre la sesión de salida 0. Android marca como obsoleto conectar efectos insert globales de esta manera y algunos fabricantes pueden bloquearlos o enrutar parte del audio por otra ruta. La app informa si el motor se pudo crear y si obtuvo el control, pero Android no ofrece una confirmación universal de que el audio de una app externa esté pasando por el efecto. **Hay que probarlo en cada teléfono y con cada ruta Bluetooth.**

El servicio utiliza una notificación persistente porque es la forma Android de mantener una tarea perceptible en segundo plano. No tiene suscripción ni bloqueo de pantalla apagada. El sistema o el fabricante todavía pueden detener el proceso, por ejemplo al forzar su cierre o aplicar restricciones agresivas de batería.

## Sobre la Mitzu MSA-9012

Los listados consultados describen una bocina de 12 pulgadas y 40 W RMS. El dato de 7,500 W es PMPO y no potencia continua. El preset MSA-9012 reduce graves y picos para dar margen digital y puede ayudar a evitar saturación o demandas bruscas, pero **no puede impedir** que actúe una protección por batería baja, temperatura, amplificador o falla física. No subas el volumen al máximo para compensar.

## Límites de audio

El limitador es digital y actúa únicamente si Android realmente enruta el audio por el efecto global. No aumenta la potencia física del bafle ni sustituye sus circuitos de protección.

## Compilar

El workflow **Android APK** compila el proyecto al hacer push a `main`. Descarga el artefacto `OAXACO-SOUND-debug-apk` en la pestaña Actions de GitHub.

## Requisitos

- Android 8.0 o posterior (API 26+).
- Modo global DynamicsProcessing: Android 9 o posterior (API 28+) y compatibilidad del fabricante.
- No requiere root.
