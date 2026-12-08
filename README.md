<p align="center">
  <img src="assets/slimdroid-icon.png" alt="SlimDroid" width="96" />
</p>

# SlimDroid

> **Idioma / Language:** **🇪🇸 Español** | [🇬🇧 English](README.en.md)

Completa **Caja de Herramientas del Sistema Android** (45+ utilidades) con diseño **Material 3 Expressive**, íconos reales de aplicaciones, gráficos interactivos y motor unificado **Shizuku (ADB / Root)**, **Root directo (`su`)** y **ADB por PC**.

[![Último Release](https://img.shields.io/github/v/release/anjelojcr/SlimDroid?label=Descargar%20APK&color=2ea44f)](https://github.com/anjelojcr/SlimDroid/releases/latest)
[![Licencia GPL-3.0](https://img.shields.io/badge/Licencia-GPL--3.0-blue.svg)](LICENSE)

## Descarga e Instalación

1. Descarga el APK firmado **`SlimDroid-v3.1.2-release.apk`** desde [GitHub Releases](https://github.com/anjelojcr/SlimDroid/releases/latest).
2. Instálalo en Android 7.0+ (API 24+). *(Si ya tienes `v2.0.1`+ instalada, puedes actualizar directo desde el botón de actualizar dentro de la app).*
3. **Bilingüe (Español / Inglés):** Sigue automáticamente el idioma del teléfono o cambia al instante en **Ajustes → Idioma de la aplicación**.

## Funcionalidades Completas (45+ Herramientas)

### Pestañas Principales (Dock flotante Material 3 deslizable)
- **Inicio**: Telemetría en vivo (RAM libre, Batería %/°C, Hz y DPI), cuadrícula de controles rápidos (Cafeína, AOD, Juegos, RAM, SystemUI, Rotación), escalas de animación con **probador interactivo en vivo** y ajuste de ancho DPI.
- **Mantenimiento**: **Limpieza rápida** en 1 toque, interruptor **Actualizar también la biblioteca multimedia**, **Borrar caché de todas las apps**, **Cerrar apps en segundo plano**, **Lista de exclusiones** directa y **Limpiador de WhatsApp**.
- **Medidor del sistema**: Superposición flotante arrastrable en tiempo real con **Mostrar superposición** y 8 métricas independientes: **FPS** (`Choreographer`), **Frecuencia de CPU**, **Temperatura de CPU**, **Frecuencia de GPU** (Adreno/Mali), **Uso de RAM**, **Nivel de batería**, **Temperatura de batería** y **Corriente de batería**.
- **Desarrollador**: Organizado en *Opciones para desarrolladores* (**Depuración USB**, **Depuración inalámbrica**, **Sensores desactivados**), *Apps* (**No mantener actividades**, **Limitar procesos en segundo plano**) y *Entrada y dibujo* (**Mostrar toques**, **Ubicación del puntero**, **Mostrar límites de diseño**, **Perfil de renderización de GPU**, **Forzar diseño RTL**) + extras.
- **Herramientas**: 8 categorías con íconos codificados por color, buscador instantáneo, filtros y **Debloater UAD-ng a pantalla completa** (con filtros por riesgo, estado y grupo, eliminación individual/por lotes incluso de apps ya desactivadas, restauración, respaldo de APK y scripts ADB).
- **Batería**: Salud y diagnóstico, alertas de carga baja/máxima, perfiles Doze/Ahorro, lista blanca de Doze y revelador de alarmas.
- **Shell**: Terminal privilegiado interactivo, Perfiles del sistema + servicio en primer plano, y Centro de notificaciones.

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
   - **Administrador de hotspot** · **Analizador de Wi-Fi** (escáner dBm en vivo, bandas 2.4/5/6 GHz y congestión de canales) · **Gestor de contraseña Wi-Fi + QR** · **Herramientas NFC** (lector UID/NDEF y escritor de Texto/URL).
8. **Ajustes rápidos del sistema (6 acciones instantáneas + Desarrollador + Respaldo)**:
   - **Bloquear rotación de pantalla (0°/90°/180°/270°)** · **Desactivar animación del teclado** · **Desactivar sugerencia de rotación** · **Quitar advertencia de volumen alto** · **Reiniciar System UI** · **Restablecer rotación** · **Opciones de desarrollador completas** · **Respaldo JSON y Actualizador directo desde GitHub Releases**.

## Compilación

```bash
./gradlew testDebugUnitTest assembleDebug
```

Para compilar un APK `release` firmado, configura las variables `SLIMDROID_KEYSTORE_*` o un archivo local `keystore.properties` (ignorado por git) y ejecuta `./gradlew assembleRelease`.

## Licencia

Licenciado bajo **GNU General Public License v3.0** (ver [`LICENSE`](LICENSE)).
