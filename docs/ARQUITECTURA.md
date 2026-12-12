# Arquitectura · AvantCode Native

Cómo está hecho el monorepo y por qué. Describe **lo que hay en el código hoy**. Lo planeado y aún sin construir se marca como *(planeado)*.
Visión y roadmap: [PLAN-MAESTRO.md](PLAN-MAESTRO.md) · Diseño: [DISENO.md](DISENO.md) · Versiones exactas: `gradle/libs.versions.toml`.

---

## 1. Estructura del repositorio

```
avantcode-native/
├── settings.gradle.kts            # incluye core/* y apps/*/shared + androidApp
├── gradle/libs.versions.toml      # catálogo único de versiones
├── build-logic/                   # convention plugins: avantcode.kmp.library, avantcode.android.app
├── core/                          # KMP compartido por las dos apps
│   ├── common/       # Resultado<T>, AppError, Ambiente, hostLocal
│   ├── network/      # cliente Ktor, llamar{}, token Bearer/Kiosco, mapeo de {error, codigo}
│   ├── auth/         # AlmacenSeguro (Keystore / Keychain), AlmacenSesion
│   ├── storage/      # Preferencias (multiplatform-settings)
│   └── designsystem/ # tokens (color, espaciado, radios, tipografía): NO componentes
├── apps/
│   ├── control/{shared, androidApp, iosApp}   # shared → framework iOS «ControlKit»
│   └── academy/{shared, androidApp, iosApp}   # shared → framework iOS «AcademyKit»
├── backend-changes/   # contratos que las apps piden a cada API
├── scripts/           # entorno, backend falso, pruebas locales, generador de íconos
└── .github/workflows/ # CI (Ubuntu para Android, macOS para iOS)
```

**Reglas:**
- **Un solo framework iOS por app.** `apps/<app>/shared` re-exporta (`export(...)`) los módulos de `core`. Dos frameworks KMP en una app duplican el runtime de Kotlin y sus tipos no son compatibles.
- **Integración con Xcode directa:** fase `./gradlew :apps:<app>:shared:embedAndSignAppleFrameworkForXcode`. Sin CocoaPods ni SPM.
- **Proyectos de Xcode con XcodeGen** (`apps/*/iosApp/project.yml`); el `.xcodeproj` no se versiona.
- **Diseño:** solo se comparten tokens. Los componentes son nativos (SwiftUI / Material 3).

## 2. Capas

```
UI nativa (SwiftUI / Compose)      ← solo dibuja el estado y manda eventos
   ↓
ViewModel compartido (androidx.lifecycle KMP) → StateFlow<UiState>
   ↓
Api / lógica (AuthApi, JornadaApi, KioscoApi…; UseCase solo si hay reglas)
   ↓
Ktor (remoto) · AlmacenSeguro / Preferencias (local)
```

## 3. Librerías

| Necesidad | Librería | Estado |
|---|---|---|
| HTTP | Ktor Client (OkHttp en Android, Darwin en iOS) | ✅ |
| JSON | kotlinx.serialization (`jsonApi` tolerante, `encodeDefaults = false`) | ✅ |
| Concurrencia | kotlinx.coroutines | ✅ |
| Fechas y zonas | kotlinx-datetime 0.8 (`kotlin.time.Instant/Clock`, `@OptIn(ExperimentalTime)`) | ✅ |
| Preferencias | multiplatform-settings | ✅ |
| Tokens seguros | `expect/actual`: Keystore AES-256-GCM (Android) / Keychain «solo este equipo» (iOS) | ✅ |
| DI | Koin | ✅ |
| Puente a Swift | SKIE (Flow → AsyncSequence, sealed → enum, suspend → async) | ✅ |
| Logs | Kermit | ✅ |
| Pruebas | commonTest + Ktor MockEngine (`ServidorFalso`) + Turbine | ✅ |
| BD local | SQLDelight | No se usa: la cola sin conexión cabe en `AlmacenSeguro` (2026-12-11). Se reconsidera si crece |
| Fallas en producción | Sentry KMP o Crashlytics | ⏳ por decidir antes de la beta (SP-06) |

**Nativo por plataforma** (el código compartido solo define la interfaz):

| Capacidad | iOS | Android |
|---|---|---|
| Ubicación (`ProveedorUbicacion`) | Core Location | `LocationManager` del sistema (sin Play Services) |
| Leer QR | VisionKit `DataScannerViewController` | `play-services-code-scanner` (no pide permiso de cámara) |
| Dibujar QR (kiosco) | CoreImage `CIQRCodeGenerator` | ZXing `core` |
| Biometría | LocalAuthentication | `androidx.biometric` (`BiometricPrompt`) |
| Video (Academy) | AVPlayer + PiP | Media3 ExoPlayer *(planeado)* |
| Push | APNs *(planeado)* | FCM *(planeado)* |

## 4. Decisiones técnicas vigentes

### Plataforma y build
| Decisión | Por qué |
|---|---|
| Kotlin 2.4.21 (no 2.5) | SKIE 0.10.16 llega solo a 2.4.21. Subir cuando SKIE soporte 2.5 |
| AGP 9 con `com.android.kotlin.multiplatform.library` y bloque `kotlin { android { } }` | En AGP 9 el `com.android.library` clásico ya no se combina con KMP |
| Apps con `compileSdk 37.2`; módulos KMP con 37.0 | Compose 1.13 exige 37.1 o más |
| Sin plugin `kotlin-android` en las apps | AGP 9 trae Kotlin integrado |
| iOS 17.0 como mínimo | Base de usuarios; las APIs nuevas van con `#available` |
| SDK de Android por CLI, JDK 17 para Gradle | CI y terminal usan las mismas versiones |
| Tema Compose duplicado en cada `androidApp` | Son unas 30 líneas. Si crece, pasa a `core:designsystem-android` |
| Ambientes `local` y `prod` (flavors / esquemas); `staging` sin crear | No hay URL de staging todavía |
| Backend local en Android por `adb reverse` + `localhost` | Desde la API 37, `10.0.2.2` cuenta como red local y se bloquea |

### Red y sesión
| Decisión | Por qué |
|---|---|
| Token por plugin propio de Ktor, no por `Auth` | Los APIs no tienen refresh token. Se revisa cuando exista `/auth/renovar` (C1) |
| `llamar { }` traduce todo a `Resultado` / `AppError` y conserva el `codigo` de los 401 | Distinguir «datos incorrectos» de «sesión vencida» |
| Sesión de Control como máquina de estados: `Iniciando → SinSesion → Desafio2FA → DebeCrearContrasena → Activa` | Un solo dueño del estado (`SesionControl`) |
| El desafío 2FA vive solo en memoria | Dura 5 min; si la app se cierra, se vuelve a entrar |
| El perfil se guarda en `AlmacenSeguro`, no en `Preferencias` | Tiene nombre y correo (datos personales) |
| Cualquier pérdida de sesión apaga la biometría (`RaizViewModel`) | La siguiente persona no hereda el bloqueo |
| `RaizViewModel internal constructor(sesion, preferencias, revisarVersion: RevisarVersion? = null)` | Permite probarlo sin `app-config` |
| Sesión larga (C1): el token de renovación va en `AlmacenSeguro` (`control.renovacion`); `RenovacionSesion` renueva si al JWT le quedan < 2 min o tras un 401, reintenta **una** vez y usa un `Mutex` | El backend rota estricto: dos renovaciones a la vez cierran la sesión |
| `/auth/renovar` y `/auth/salir` van por un cliente HTTP sin token | Que renovar nunca se llame a sí mismo |
| Cola sin conexión (`ColaMarcajes`) cifrada en `AlmacenSeguro`; cada marcaje lleva `id_cliente` y se envía en orden, de uno en uno, con `origen: 'sin_conexion'` | Lleva la ubicación; el backend es idempotente por `id_cliente` y exige orden |
| Un 4xx al enviar la cola saca el marcaje y pide corrección; sin red, 401, 408, 429, 5xx y los 403 de empresa lo conservan | Un error de datos se repetiría siempre y atoraría la cola |
| `MonitorRed` (`ConnectivityManager` / `NWPathMonitor`) dispara el envío al volver la red | No depender de que la persona abra Hoy |
| Push: `ProveedorTokenPush` por plataforma, hoy `SinPush`; `RegistroPush` registra al activarse la sesión y borra al salir | El token real espera Firebase / APNs (P10) sin dependencias nuevas |

### Kiosco y app-config (SP-05)
| Decisión | Por qué |
|---|---|
| La llave del kiosco va en `AlmacenSeguro` con la clave `control.kiosco` | Es una credencial; nunca en `Preferencias` |
| Cliente HTTP propio `named("kiosco")` con `EsquemaAutorizacion.Kiosco` (`Authorization: Kiosco <llave>`); `ModoKiosco : ProveedorToken` | No mezclar la llave con la sesión de una persona |
| Hora del servidor (desfase con `ahora`) en la zona de la sucursal | El reloj del equipo no es confiable |
| QR = `"$urlPanel/panel/marcar?k=<qr>"`, recargado cada 25 s | El servidor lo rota cada 30 s; es el mismo enlace que la web |
| `KIOSCO_INACTIVO` → `modo.desactivado()` (vuelve a ACTIVANDO) | El dueño desactivó el kiosco desde el panel |
| `necesitaActualizar(version, minima)` compara numérico; nulo o basura → `false`; un 404 de `/app-config` se tolera | El endpoint (C6) aún no existe y no debe bloquear la app |
| El código de activación se guarda crudo y se normaliza solo en `codigoNormalizado` (8 alfanuméricos) | Reescribirlo mientras el teclado compone pierde letras |
