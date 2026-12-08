# SlimDroid

> **Idioma / Language:** **🇪🇸 Español** | [🇬🇧 English](README.en.md)

Completa **Caja de Herramientas del Sistema Android** desarrollada con **Kotlin** y **Jetpack Compose (Material 3)**, impulsada por un motor unificado de ejecución con **Shizuku (ADB / Root)**, **Root directo (`su`)** y **ADB por PC**.

[![Último Release](https://img.shields.io/github/v/release/anjelojcr/SlimDroid?label=Descargar%20APK&color=2ea44f)](https://github.com/anjelojcr/SlimDroid/releases/latest)
[![Licencia GPL-3.0](https://img.shields.io/badge/Licencia-GPL--3.0-blue.svg)](LICENSE)

## Descarga e Instalación

1. Descarga el APK firmado **`SlimDroid-vX.Y.Z-release.apk`** desde [GitHub Releases](https://github.com/anjelojcr/SlimDroid/releases/latest).
2. Instálalo en tu dispositivo Android (Android 7.0+ / API 24+).
3. **Actualizaciones dentro de la app:** Una vez instalada, SlimDroid comprueba nuevas versiones automáticamente y permite descargarlas e instalarlas directo desde la app (o en silencio en 1 toque con Shizuku/Root).
4. **Idioma Español / Inglés:** Sigue automáticamente el idioma del sistema y también incluye un selector manual en **Ajustes → Idioma de la aplicación** (`Sistema / Español / English`).

## Funcionalidades (32+ Herramientas)

### 1. Inicio, Pantalla y Visuales
- **Control de Escalas de Animación**: Ventana, transición y duración del animador con deslizadores precisos, atajos rápidos (`0x`–`2x`) y presets guardados.
- **Ancho de Pantalla (DPI)**: Calculadora de ancho mínimo (`dp`), aplicación mediante `wm density`, restablecimiento y presets personalizados.
- **Gestor de Tasa de Refresco (Hz)**: Fijar Hz soportados (mínimo y pico), restablecer a modo adaptativo y reglas de Hz por aplicación.
- **Ancho DPI por Aplicación**: Configura un ancho mínimo personalizado para apps específicas.
- **Iconos de Barra de Estado**: Oculta o muestra cualquiera de los 41 slots de `icon_blacklist` al instante.
- **Colores del Sistema (Monet)**: Paleta de acento hexadecimal personalizada en Android 12+, 7 estilos de paleta Material You, control de contraste, modo oscuro y restauración del estado original.
- **Controles Rápidos**: Pantalla siempre activa (AOD / `doze_always_on`), Cafeína (pantalla encendida), Liberar RAM y Reiniciar SystemUI.

### 2. Debloater y Gestión de Apps
- **Debloater (UAD-ng)**: Catálogo remoto `uad_lists.json` con sincronización condicional (`ETag` / `If-None-Match`), niveles de riesgo y categorías, protecciones críticas de seguridad (Launcher, teclados IME, teléfono, SMS, UID `< 10000`, `FLAG_PERSISTENT`, `sharedUserId` críticos, riesgo Peligroso), acciones individuales y por lotes (Desactivar / Eliminar / Restaurar / Restaurar todo), inspección de íconos/metadatos de apps eliminadas, respaldo de APK y exportación de scripts ADB.
- **Extractor de APK**: Extrae archivos `.apk` individuales o paquetes divididos `.apks` en `Downloads/SlimDroid/Extracted/`.
- **Instalador APK por Shell**: Instalación silenciosa de `.apk` simples o paquetes divididos `.apks`/`.zip` mediante `pm install-create/write/commit` (por `stdin`, 100% compatible con Shizuku y Root) con soporte para `-r`, `-d`, `-g` y `--bypass-low-target-sdk-block`.
- **Gestor de Permisos**: Revisa y cambia permisos peligrosos (`pm grant` / `pm revoke`), reconcede permisos revocados y configura reglas de autorevocación automática.
- **Forzar Detención Automática**: Lista de apps en segundo plano a detener, cierre masivo de apps de usuario y lista de exclusiones.
- **Lanzador de Actividades**: Inspecciona todas las actividades exportadas y ocultas de cualquier app y ábrelas directamente (`am start -n`).

### 3. Rendimiento y Juegos
- **Optimizador ART (`dex2oat`)**: Compila una app o todo el sistema (`speed-profile`, `speed`, `everything`, `quicken`, `verify`, `reset`).
- **Monitor de Sistema y RAM**: Uso de RAM en vivo, frecuencias de cada núcleo CPU, sensor térmico pico, liberación de RAM (`am kill-all` + `pm trim-caches`) y ventana flotante de FPS/RAM/CPU (`FpsOverlayService`).
- **Modo Juego**: Fija los Hz máximos, ajusta la caché de texturas HWUI a 96 MB, limita procesos en segundo plano, pausa la sincronización automática, libera RAM y restaura los valores previos al desactivarlo.
- **Gráficos y HWUI**: Selector de renderizador SkiaGL / SkiaVulkan, caché de texturas, desactivar superposiciones HW (`SurfaceFlinger txn 1008`), regiones sucias, sobredibujado GPU y drivers ANGLE por app.
- **Hilos de CPU por App**: Topología de clústeres CPU + fijado de afinidad (`taskset`) y prioridad (`renice`).

### 4. Batería y Energía
- **Ajustes de Batería y Doze**: Perfiles Doze (`device_idle_constants`) y Ahorro de batería (`battery_saver_constants`), Forzar/Liberar Deep Doze, Modo de rendimiento fijo y 10 políticas de energía.
- **Salud de Batería y Alertas**: Voltaje, corriente (mA), temperatura (°C), salud, contador de carga, ciclos, estado Deep Doze y alertas por límite mínimo/máximo de carga (`BatteryAlertService`).
- **Lista Blanca de Doze**: Inspecciona, agrega y quita paquetes de `dumpsys deviceidle whitelist`.
- **Revelador de Alarmas**: Muestra la próxima alarma y los despertares programados de `dumpsys alarm`.

### 5. Opciones de Desarrollador, Terminal Shell y Sistema
- **Opciones de Desarrollador**: Más de 15 interruptores instantáneos (ADB USB/Inalámbrico, No conservar actividades, Límite de procesos, Mostrar toques, Puntero, Límites de diseño, Perfil GPU, Forzar RTL, Segundos en reloj, Animaciones de teclado, Sugerencias de rotación, Aviso de volumen alto, Desactivar sensores).
- **Terminal Shell Privilegiado**: Consola interactiva con Shizuku/Root, visor de salida, sugerencias rápidas y comandos guardados.
- **Restablecer Ajustes del Sistema**: Revierte en un toque todos los cambios de pantalla, HWUI, Doze, desarrollador y permisos a valores de fábrica.

### 6. Red y Utilidades
- **Contraseñas Wi-Fi y QR**: Visualiza redes Wi-Fi guardadas y contraseñas (Root/Shizuku) y genera códigos QR `WIFI:` escaneables.
- **Gestor de Zona Wi-Fi (Hotspot)**: Escáner de clientes conectados (`ip neigh`) y diagnóstico de anclaje de red (`dumpsys tethering`).
- **Operadora e Info SIM**: Diagnóstico del operador y preferencia de etiqueta de red.
- **Limpiador de WhatsApp**: Escanea y limpia carpetas multimedia de WhatsApp y WhatsApp Business.
- **Limpiador de Enlaces**: Elimina parámetros de rastreo (`utm_*`, `fbclid`, `gclid`, `si`, `igshid`, etc.), expande acortadores y se integra al menú **Compartir** de Android (`ShareActionsActivity`).
- **Autocopiador de Códigos OTP**: Detecta automáticamente códigos 2FA/OTP en notificaciones entrantes y los copia al portapapeles.
- **Acciones de Capturas**: Captura (`screencap`), explora, comparte y elimina capturas recientes.

### 7. Automatización, Notificaciones, Tiles de Ajustes Rápidos y Respaldo
- **Perfiles del Sistema y Acciones en Primer Plano**: Combina animaciones, DPI, Hz, Doze, modo oscuro y scripts Shell en perfiles de 1 toque + servicio `ForegroundAppWatcherService`.
- **Centro de Notificaciones**: `SlimNotificationListenerService` con reglas personalizadas (Encender pantalla, Destello de color en pantalla, Destello con linterna, Descartar) e historial local.
- **Remapeador de Botones**: Acciones de pulsación larga para Encendido/Volumen (Linterna, Captura, Cerrar app activa, Reproducir/Pausar, Reiniciar SystemUI, Shell personalizado).
- **10 Tiles de Ajustes Rápidos**: Cafeína, Pantalla siempre activa, Modo Juego, Reiniciar SystemUI, Captura de pantalla, Modo de sonido, Preset de animación, Ancho de pantalla, Perfil del sistema y Shell rápido.
- **Respaldo y Restauración**: Exporta e importa en JSON todos los presets, perfiles, reglas, comandos y el historial del debloater.
- **Actualizador Integrado (GitHub Releases)**: Verifica nuevas versiones desde la barra superior o Ajustes, muestra novedades y tamaño del APK, descarga con barra de progreso e instala directo con el instalador de Android o en silencio por Shizuku/Root.

## Compilación

```bash
./gradlew testDebugUnitTest assembleDebug
```

Para generar un APK `release` firmado, define tu keystore por variables de entorno o en un archivo local `keystore.properties` (ignorado por git):

```bash
SLIMDROID_KEYSTORE_PATH=slimdroid-release.jks \
SLIMDROID_KEYSTORE_PASSWORD=... \
SLIMDROID_KEY_ALIAS=slimdroid \
SLIMDROID_KEY_PASSWORD=... \
./gradlew assembleRelease
```

## Licencia

Licenciado bajo **GNU General Public License v3.0** (ver [`LICENSE`](LICENSE)).
Las valoraciones del debloater se descargan dinámicamente del proyecto open-source [Universal Android Debloater Next Generation (UAD-ng)](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation).
