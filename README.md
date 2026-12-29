# La Fan 96.9 FM — App Oficial Android (API 36)

Aplicación Android nativa oficial de **La Fan 96.9 FM** (Juan José Castelli, Chaco), desarrollada por **Comunicarte Argentina**.

## Características principales
- **Android API 36** (compileSdk 36 / targetSdk 36) con compilación automatizada `.aab` firmado en GitHub Actions.
- **Audio FM (Media3 / MediaSessionService):** reconexión automática ante cortes de red, notificación `MediaStyle`, pantalla bloqueada y metadata Bluetooth (AVRCP).
- **Video en Vivo In-App (LocucionAR):** reproductor directo embebido (`streaming7.locucionar.com:2020/VideoPlayer/radiofan969?autoplay=1`) con **pantalla completa y giro horizontal nativo**, botón **"Solo Audio (FM)"** y barra de **mensaje rápido al vivo**.
- **Estética Frosted Cool-Gray** con acento rojo carmesí y **Splash Screen de 3,7 s** con firma Comunicarte Argentina.
- **Configuración remota** vía `docs/config.json` en GitHub Pages con caché offline.
- **Modo Conducción** oscuro de alto contraste, Temporizador/Despertador, Grilla con recordatorios, Clima en vivo de Castelli y Widgets Android 4×1 y 4×2.

## Compilación en GitHub
1. Subí este proyecto a `https://github.com/comunicarteargentina/la-fan-969-android`.
2. Activá **Settings -> Pages -> Branch: main / Folder: /docs**.
3. Cargá los 4 Secrets en **Settings -> Secrets and variables -> Actions**:
   - `KEYSTORE_BASE64`
   - `KEYSTORE_PASSWORD`
   - `KEY_ALIAS`
   - `KEY_PASSWORD`
4. Ejecutá el workflow **Build Signed Release AAB (API 36)** en la pestaña **Actions** y descargá el `.aab`.
