# SP-01 · Esqueleto del monorepo + `core:*` + apps «hola» + CI

**Objetivo:** que el monorepo compile y que las dos apps llamen a `GET /api/salud` con el núcleo KMP compartido.
**Criterio de terminado:** pruebas de `commonTest` en verde · las apps de Android y de iOS muestran «Conectado» contra producción · CI en verde.
**Estado:** 🟡 Android ✅ · iOS ✅ · CI escrito, sin correr (espera `gh auth login` y el repositorio remoto, P3).

## Checklist

### Gradle ✅
- [x] Wrapper de Gradle 9.9.3 · catálogo `gradle/libs.versions.toml`
- [x] `build-logic` con convention plugins:
  - `avantcode.kmp.library`: KMP con Android + `iosArm64` + `iosSimulatorArm64`, namespace automático, pruebas en la JVM
  - `avantcode.android.app`: app con Compose, flavors `local`/`prod`, release con R8
- [x] Configuration cache y build cache activados

### Núcleo `core/*` ✅ (13 pruebas en verde)
- [x] `core:common`: `Resultado<T>`, `AppError` (SinConexion, NoAutorizado{codigo}, Servidor{codigo}, Desconocido), `Ambiente`, `hostLocal`
- [x] `core:network`: cliente Ktor (OkHttp en Android, Darwin en iOS), JSON tolerante, timeouts, token automático (`Bearer` o `Kiosco`), `llamar { }` que traduce `{error, codigo}` y fallas de red; `SaludApi`
- [x] `core:auth`: `AlmacenSeguro` (Android: Keystore AES-256-GCM; iOS: Keychain, solo este equipo), `AlmacenSesion` con `StateFlow<EstadoSesion>`
- [x] `core:storage`: `Preferencias` (multiplatform-settings). SQLDelight se pospone a SP-05 (cola offline)
- [x] `core:designsystem`: tokens `ColoresAC`, `EspaciadoAC`, `RadiosAC`, `TipografiaAC` tomados de las variables `--ac-*` de la web

### Apps ✅ Android / ✅ iOS
- [x] `apps/control/shared` → framework `ControlKit` (estático, re-exporta `core/*`, SKIE); Koin; `HolaViewModel` compartido + pruebas
- [x] `apps/academy/shared` → framework `AcademyKit` (misma estructura)
- [x] `apps/control/androidApp` (`mx.avantcode.control`) y `apps/academy/androidApp` (`mx.avantcode.academy`): Compose + Material 3 con los tokens
- [x] Probado en el emulador `Pixel_API_37`: las dos apps muestran **Conectado** contra producción; el flavor `local` sin backend muestra «Sin conexión»
- [x] HTTP sin cifrar permitido solo en el flavor `local` y solo para `localhost` (backend local por `adb reverse`, ver SP-02)
- [x] **iOS:** `apps/*/iosApp/project.yml` (XcodeGen; el `.xcodeproj` no se versiona), SwiftUI, iOS 17+, fase previa `embedAndSignAppleFrameworkForXcode`. Configuraciones Debug (prod), Local (backend :5200/:5100) y Release
- [x] **iOS:** `iosMain` compila (Keychain, Darwin); 57 pruebas en verde en el simulador; Academy iOS muestra **Conectado** contra producción

### CI ⏳
- [x] `.github/workflows/ci.yml`: pruebas + APKs (Ubuntu), link de `ControlKit`/`AcademyKit` y pruebas en simulador (macOS)
- [ ] Primer push → espera P3 (`gh auth login`) y crear el repositorio remoto
- [x] `xcodebuild` de Control y Academy (simulador, sin firma) en el job de macOS

## Decisiones técnicas
| Decisión | Por qué |
|---|---|
| **Kotlin 2.4.21** (no 2.5.0) | SKIE 0.10.16 solo soporta hasta 2.4.21. Subir cuando SKIE soporte 2.5 |
| AGP 9.5.3 con `com.android.kotlin.multiplatform.library` | En AGP 9 el `com.android.library` clásico ya no se combina con KMP. Bloque `kotlin { android { } }` (el nombre `androidLibrary` quedó obsoleto) |
| Apps con `compileSdk 37.2` (`compileSdkMinor = 2`) | Compose 1.13 exige 37.1+. Los módulos KMP compilan contra 37.0 |
| Sin plugin `kotlin-android` en las apps | AGP 9 trae Kotlin integrado |
| Un framework iOS por app, estático, que re-exporta `core/*` | Dos frameworks KMP duplican el runtime de Kotlin y sus tipos no son compatibles |
| Token por plugin propio y no por `Auth` de Ktor | Los APIs no tienen *refresh token*; el plugin `Auth` solo agregaría complejidad. Se revisa en SP-04 (`/auth/renovar`) |
| Tema Compose duplicado en cada `androidApp` | Son ~30 líneas. Si crece, se mueve a un módulo `core:designsystem-android` |
| Ambiente `staging` sin crear | No hay URL de staging todavía |

## Cómo se usa
```bash
./gradlew testAndroidHostTest                                   # todas las pruebas de commonTest
./gradlew :apps:control:androidApp:installProdDebug             # instalar Control (prod) en el emulador
./scripts/backend-local.sh && ./gradlew :apps:control:androidApp:installLocalDebug   # Control contra el backend de la Mac (:5200)
./gradlew :apps:academy:androidApp:installProdDebug             # Academy (prod)
./gradlew :apps:control:shared:linkDebugFrameworkIosSimulatorArm64   # framework iOS (requiere Xcode)
```

## Avisos
- ~~**iCloud:** el Escritorio duplicaba los archivos de Gradle~~: resuelto al mover el repo a `~/Projects/Avantcode` (P8, 2026-12-06). `scripts/excluir-icloud.sh` ya no hace falta.
- ~~En el flavor `local` el error tardaba ~20 s~~: la causa era la protección de red local de la API 37 con `10.0.2.2`. Resuelto en SP-02 con `adb reverse` + `localhost`.

## Registro
- 2026-12-04: esqueleto, núcleo, apps Android y CI. 13 pruebas en verde, las dos apps conectan con producción en el emulador.
