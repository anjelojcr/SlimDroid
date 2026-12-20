<p align="center">
  <img src="assets/slimdroid-icon.png" alt="SlimDroid" width="96" />
</p>

# DroidForge *(antes SlimDroid)*

> **Idioma / Language:** **🇪🇸 Español** | [🇬🇧 English](README.en.md)

Completa **Caja de Herramientas del Sistema Android** (**78+ utilidades · 100% bajo demanda / Modo Cero 2do Plano**) rediseñada con **Material 3 Expressive (Google Stitch)**, vistas nativas aceleradas en Java (`Canvas`), **Bloqueo con Huella/PIN**, **Favoritos y Recientes en Inicio**, **Auditor de Privacidad (Cámara/Mic/GPS/Portapapeles)**, **Escáner Pre-Instalación de APK (ABI/firma/downgrade/trackers/SHA)**, **Panel Web Local desde PC (Wi-Fi + PIN temporal, auto-apagado al salir)**, **Historial de Batería y Temperatura sin 2do plano (`batterystats`)**, **Benchmark UFS/eMMC + Micrófono dB + Háptico**, **Doctor de Errores y Fallos (con modo vigilar en vivo solo en pantalla)**, **Motor de Automatización (Si X → Haz Y)**, **Salud Total 0–100**, **Snapshot Antes/Después + Revertir**, **Hub de Ajustes Ocultos (100% offline)**, **DNS Privado 1-Tap**, **Suite DevTools Pro**, **OTA con verificación SHA-256** y motor unificado **Shizuku (ADB / Root)**, **Root directo (`su`)** y **ADB por PC**.

[![Último Release](https://img.shields.io/github/v/release/anjelojcr/SlimDroid?label=Descargar%20APK&color=2ea44f)](https://github.com/anjelojcr/SlimDroid/releases/latest)
[![Licencia GPL-3.0](https://img.shields.io/badge/Licencia-GPL--3.0-blue.svg)](LICENSE)

## Descarga e Instalación

1. Descarga el APK firmado **`DroidForge-v5.0.1-release.apk`** desde [GitHub Releases](https://github.com/anjelojcr/SlimDroid/releases/latest).
2. Instálalo en Android 7.0+ (API 24+). *(Conserva el mismo `applicationId` y firma V3 que SlimDroid `v2.0.1`+, así que actualiza directo desde el botón OTA sin perder tus perfiles).*
3. **Bilingüe (Español / Inglés):** Sigue automáticamente el idioma del teléfono o cambia al instante en **Ajustes → Idioma de la aplicación**.

## Funcionalidades Completas (78+ Herramientas · Cero 2do Plano)

### Pestañas Principales (Dock flotante Material 3 deslizable + Búsqueda Global)
- **Inicio**: Cockpit de telemetría en vivo (RAM libre, Batería %/°C, Espacio libre, Pantalla Hz/DPI), controles rápidos (Cafeína, AOD, Juegos, RAM, SystemUI, Rotación), escalas de animación con **probador en vivo**, cuadro numérico directo de DPI y **Accesos rápidos Pro** (Firewall sin VPN, Autoarranque, Inspector APK, Logcat).
- **Mantenimiento**: **Limpieza rápida**, **Analizador profundo de RAM (`dumpsys meminfo`)**, **Analizador de Almacenamiento y Archivos Pesados (>20 MB y APKs antiguos)**, **Gestor de Autoarranque (`BOOT_COMPLETED`)**, **Mantenimiento programado**, caché global y **Limpiador de WhatsApp**.
- **Medidor del sistema**: **Gráfica histórica en tiempo real en Java `Canvas` (CPU/Batería/RAM)** + superposición flotante personalizable (posición guardada, opacidad, texto, modo **tocar a través** y pausa con pantalla apagada) con **9 métricas en vivo (incluyendo Velocidad de red ↓/↑ KB/s · MB/s)**.
- **Desarrollador**: Launchpad DevTools Pro (**Logcat en vivo**, **Inspector Layout UI con mapa interactivo + XML**, **Selector de Color 9x**, **Guías/Regla flotante y medidor de fuentes**, **Copiar Texto de cualquier app**, **Laboratorio JSON/Hash/Multilínea/getprop**, **Probador de Intents/Deep Links** y **Ajustes Ocultos**), más 18+ toggles instantáneos (Sobredibujado GPU, MSAA 4x, Modo Estricto, Pantalla activa al cargar, Servicios activos y SystemUI Tuner).
- **Herramientas**: 8 categorías Material 3 Expressive, **Hub de Ajustes Ocultos (48+ menús AOSP/MIUI/HyperOS/Samsung/OnePlus/Snapdragon/MTK + explorador de `com.android.settings` + favoritos + anclaje al escritorio)**, **DNS Privado 1-Tap (AdGuard/Cloudflare/Quad9/Mullvad/NextDNS)**, **Altavoz (Expulsar Agua 165–420 Hz) + Test OLED + Multi-Touch**, **Debloater UAD-ng con `executeBatch` + Multi-Usuario + Eliminar a la fuerza con respaldo APK**, **Firewall sin VPN**, **Inspector APK (AXML/DEX/Packer/X.509/`.so`)** y **Quitar advertencia de volumen alto (`audio_safe_volume_state=2` + CSD + persistencia al reiniciar)**.
- **Batería**: Medidor circular animado de 270° en Java (`Canvas`), telemetría en vivo (Temperatura, Corriente mA, Voltaje y Potencia en Watts), alertas de carga baja/máxima, perfiles Doze/Ahorro, lista blanca de Doze con selector visual de apps y revelador de alarmas.
- **Shell**: Consola interactiva con cabecera cyber-terminal en Java, indicador `EXIT`, **historial reciente de comandos**, Perfiles del sistema + servicio inteligente con pausa en reposo, y Centro de notificaciones.
- **Extra**: **Widget de escritorio**, **12 Mosaicos de Ajustes Rápidos (incluyendo Límites de diseño y Guías/Regla)**, **Arranque automático al reiniciar** y **Selector visual de apps** en Hz/DPI por app.

### Categorías en Herramientas
1. **Aplicaciones (9)**:
   - **Administrador de actividades** · **Compilador de apps (ART)** · **Debloater (UAD-ng)** · **Desactivador automático de permisos** · **Detención forzada automática** · **Grupo de espera de apps (Standby Buckets)** · **Historial de actividad (gráficos de uso)** · **Límite de datos (NetPolicy)** · **Operaciones de apps (AppOps)**.
2. **Herramientas de APK (3)**:
   - **Cambiador de icono de APK** (icono adaptativo + acceso directo en inicio o APK parcheado) · **Extractor de APK / .apks** · **Instalador de APK por Shell** (`stdin` compatible con Shizuku y Root).
3. **Accesos directos y automatización (9)**:
   - **Accesos directos** · **Acciones de captura** · **Actualizaciones en vivo (Live Activity overlay)** · **Copiador de OTP** · **Guardar en el dispositivo** (menú Compartir universal `*/*` + carpeta SAF) · **Reasignar botones** · **Limpiador de enlaces** · **Limpiador de WhatsApp** · **Centro de notificaciones**.
4. **Interfaz del sistema (6)**:
   - **Administrador de iconos de la barra de estado (41 slots)** · **Base de datos de ajustes (`System` / `Secure` / `Global`)** · **Colores del sistema (Monet)** · **Mosaicos de ajustes rápidos (10 QS Tiles)** · **Nombre del operador** · **Revelador de alarma**.
5. **Pantalla y rendimiento (7)**:
   - **Ajuste de HWUI** · **Anulación de API gráfica (ANGLE por app)** · **Hilos por app (CPU `taskset`/`renice`)** · **Tasa de refresco (Hz)** · **Ancho DPI por app** · **Modo Juego** · **Monitor de sistema y RAM (overlay flotante)**.
6. **Dispositivo (1)**:
   - **Revisión del dispositivo**: Diagnóstico de hardware, SoC, SELinux, Root/Shizuku, Treble, A/B, barras de RAM/almacenamiento, sensores y **pruebas interactivas** (test de pantalla/píxeles muertos, vibración y linterna).
7. **Conectividad (4)**:
   - **DNS Privado 1-Tap (DoT)** · **Firewall sin VPN** · **Administrador de hotspot** · **Analizador de Wi-Fi** (escáner dBm en vivo, bandas 2.4/5/6 GHz, congestión de canales, **fabricante OUI del router** y **auditoría pasiva de Evil Twin / Rogue AP**) · **Gestor de contraseña Wi-Fi + QR** · **Herramientas NFC** (lector UID/NDEF y escritor de Texto/URL).
8. **Ajustes rápidos del sistema (6 acciones instantáneas + Desarrollador + Respaldo)**:
   - **Bloquear rotación de pantalla (0°/90°/180°/270°)** · **Desactivar animación del teclado** · **Desactivar sugerencia de rotación** · **Quitar advertencia de volumen alto** · **Reiniciar System UI** · **Restablecer rotación** · **Opciones de desarrollador completas** · **Respaldo JSON y Actualizador directo desde GitHub Releases**.

## Compilación

```bash
./gradlew testDebugUnitTest assembleDebug
```

Para compilar un APK `release` firmado, configura las variables `SLIMDROID_KEYSTORE_*` o un archivo local `keystore.properties` (ignorado por git) y ejecuta `./gradlew assembleRelease`.

## Licencia

Licenciado bajo **GNU General Public License v3.0** (ver [`LICENSE`](LICENSE)).
