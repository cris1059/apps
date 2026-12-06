# SP-00 · Entorno de la Mac

**Objetivo:** dejar la Mac lista para compilar y correr apps KMP en Android e iOS.
**Criterio de terminado:** `./scripts/verificar-entorno.sh` sin ❌ y `kdoctor` sin ✖ (salvo CocoaPods, que no se usa).
**Estado:** ✅ Android e iOS completos · cuentas pendientes del usuario.

## Equipo
- Apple Silicon (arm64). Al iniciar tenía macOS 15.5; hoy macOS 27.2.1.

## Checklist

### Android ✅
- [x] JDK 17 (Homebrew `openjdk@17` 17.0.21) — `JAVA_HOME` en `~/.zshrc`
- [x] Android command-line tools (Homebrew `android-commandlinetools`)
- [x] Android SDK en `~/Library/Android/sdk` (mismo sitio que usa Android Studio)
  - `platform-tools`, `emulator` 37.3, `cmdline-tools;latest`
  - `platforms;android-37.0`, `build-tools;37.0.0`
  - `system-images;android-37.0;google_apis_playstore;arm64-v8a`
- [x] Licencias del SDK aceptadas
- [x] Emulador `Pixel_API_37` (Pixel 8, API 37)
- [x] Android Studio 2026.2 (Homebrew cask, JBR 25 incluido)
- [x] Plugin **Kotlin Multiplatform** (`com.jetbrains.kmm`) instalado en Android Studio por CLI

### Herramientas ✅
- [x] `kdoctor` 1.1.0 — diagnóstico de KMP
- [x] `xcodes` 2.1.0 + `aria2` — instalar/cambiar versiones de Xcode desde terminal
- [x] `gh` 2.103 — GitHub CLI
- [x] `git` 2.39 (Apple)
- [x] Script `scripts/verificar-entorno.sh`

### iOS ✅
- [x] macOS 27.2.1
- [x] Xcode 27.2 (27B52) + simulador iOS 27.2
- [x] `xcode-select` apuntando a Xcode, licencia aceptada
- [x] `xcodegen` 2.49 (Homebrew): genera los `.xcodeproj` desde `project.yml`

### Cuentas ⏳ (→ SP-00.2)
- [ ] `gh auth login`
- [ ] Apple Developer Program (99 USD/año) — necesario para TestFlight y App Store
- [ ] Google Play Console (25 USD, una vez)

### Decisiones ⏳ (→ SP-00.3)
- [ ] Academy: pagos en móvil → *reader app* (recomendado) o compras integradas
- [ ] Control: aceptar marcajes sin conexión como «en revisión»

## Decisiones técnicas tomadas
- **Sin CocoaPods:** el framework KMP se integra en Xcode con `embedAndSignAppleFrameworkForXcode`. kdoctor marca CocoaPods como advertencia; se ignora a propósito.
- **JDK 17** para Gradle/CLI; Android Studio usa su propio JBR 25.
- **SDK fuera de Android Studio** (por CLI) para que CI y terminal usen las mismas versiones.

## Avisos conocidos
- kdoctor 1.1.0 sigue diciendo «Kotlin Multiplatform Mobile Plugin: not installed» aunque el plugin nuevo **Kotlin Multiplatform** sí está (`~/Library/Application Support/Google/AndroidStudio2026.2.1/plugins/kmm-plugin`). Es un falso positivo de esa versión de kdoctor: confirmar en Android Studio › Settings › Plugins.
- kdoctor dice «Java not found» si la terminal no cargó `~/.zshrc`. Abre una terminal nueva o corre `source ~/.zshrc`.

---

## SP-00.1 · macOS + Xcode ✅
Resuelto el 2026-12-06: macOS 27.2.1, Xcode 27.2 (27B52) y simulador iOS 27.2. Las instrucciones de instalación y el intento fallido con App Store están en la [BITACORA](../BITACORA.md).

## SP-00.2 · Cuentas (pendiente del usuario)
1. `gh auth login` (navegador).
2. Alta en Apple Developer Program como organización (necesita número D-U-N-S de la empresa; puede tardar días → iniciar ya).
3. Alta en Google Play Console como organización (verificación de identidad; también tarda).

## Registro
- **2026-12-06** — Xcode 27.2 verificado; XcodeGen instalado. Repo movido a `~/Projects/Avantcode`.
- **2026-12-04** — Inventario; instalación de JDK 17, kdoctor, xcodes, aria2, gh, Android cmdline-tools, Android Studio 2026.2, SDK API 37, emulador, plugin KMP. iOS bloqueado por macOS 15.5. Ver [BITACORA](../BITACORA.md).
