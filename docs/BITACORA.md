# Bitácora

## 2026-12-04 · SP-00 Entorno

**Análisis previo**
- Revisados `web/avantcode-academy` (README, API.md) y `web/avantcode-control` (README, rutas `auth`, `jornada`, `kiosco`, `dispositivos`, `mi`, middleware de sesión, `utils/kiosco.js`).
- Revisado `mobile/control-academy` (Capacitor) solo para permisos, bundle IDs y endpoints. Queda archivado.
- Hallazgos y plan → [PLAN-MAESTRO.md](PLAN-MAESTRO.md). Cambios de API → [backend-changes/](../backend-changes/).

**Decisión de estructura**
- Monorepo `mobile/avantcode-native` con las dos apps: comparten `core/` (red, sesión, almacenamiento, tokens de diseño). Control primero.

**Instalado (Homebrew, sin sudo)**
| Herramienta | Versión |
|---|---|
| openjdk@17 | 17.0.21 |
| kdoctor | 1.1.0 |
| xcodes | 2.1.0 |
| aria2 | 1.37.0 |
| gh | 2.103.2 |
| android-commandlinetools (cask) | sdkmanager 1.1 |
| android-studio (cask) | 2026.2 |

**Android SDK** (`~/Library/Android/sdk`, licencias aceptadas)
- platform-tools, emulator 37.3.10, cmdline-tools;latest, platforms;android-37.0, build-tools;37.0.0, system image android-37.0 Google Play arm64.
- AVD `Pixel_API_37` creado.
- Plugin Kotlin Multiplatform (`com.jetbrains.kmm`) instalado en Android Studio vía `studio installPlugins`.

**Configuración**
- `~/.zshrc`: bloque «AvantCode Native» con `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT` y `PATH`. Respaldo previo: `~/.zshrc.bak-2026-12-04`.

**Resultado de verificación**
- `scripts/verificar-entorno.sh`: 16 ✅ / 4 ❌ (Xcode, xcode-select, simulador iOS, gh sin sesión).
- `kdoctor`: ✓ SO, ✓ Java; ! Android Studio (falso positivo del plugin); ✖ Xcode; ! CocoaPods (no se usa).

**Bloqueos**
- macOS 15.5 no admite Xcode vigente → SP-00.1 (actualizar a macOS 27.2.1, requiere reinicio).

## 2026-12-04 · SP-01 Esqueleto (parte Android)

**Entorno**
- macOS ya actualizado por el usuario a 27.2.1 (P1 cerrado). Xcode todavía no instalado.
- Instalado `gradle` 9.9.3 (Homebrew), solo para generar el wrapper.
- Instalado `platforms;android-37.2`: Compose 1.13 lo exige (AAR metadata pide compileSdk ≥ 37.1).

**Versiones elegidas** (consultadas en Maven Central / Google Maven el mismo día)
- Kotlin 2.4.21 (no 2.5.0: SKIE 0.10.16 solo llega a 2.4.21) · AGP 9.5.3 · Gradle 9.9.3
- Ktor 3.6.2 · coroutines 1.11.0 · serialization 1.13.0 · datetime 0.8.0 · Koin 4.2.2 · Kermit 2.2.0
- lifecycle 2.11.1 · Compose BOM 2026.12.00 · multiplatform-settings 1.3.0 · Turbine 1.2.1

**Hecho**
- Gradle: wrapper, catálogo, `build-logic` con `avantcode.kmp.library` y `avantcode.android.app`.
- `core:common`, `core:network`, `core:auth`, `core:storage`, `core:designsystem`.
- `apps/{control,academy}/shared` (frameworks `ControlKit`/`AcademyKit`, Koin, `HolaViewModel`) y `androidApp` (Compose).
- CI en `.github/workflows/ci.yml`.
- `/api/salud` verificado en producción para los dos APIs.

**Verificación**
- `./gradlew testAndroidHostTest assembleDebug`: BUILD SUCCESSFUL, **13 pruebas, 0 fallas**.
- Emulador `Pixel_API_37`: Control y Academy (prod) muestran «Conectado» con la hora del servidor; Control (local, backend apagado) muestra «Sin conexión».

**Problema encontrado: iCloud**
- El Escritorio está sincronizado con iCloud Drive. iCloud creó 568 copias `archivo 2.ext` dentro de `build/`, el build falló (`network_security_config 2.xml`) y tardó 8 min.
- Solución: `scripts/excluir-icloud.sh` pone `com.apple.fileprovider.ignore#P` en las carpetas generadas. Build limpio después: 16–22 s, 0 duplicados. Pendiente P8: decidir si el repo sale del Escritorio.

**Sin verificar**
- Código `iosMain` (Keychain, motor Darwin, inicio de Koin en iOS): escrito pero no compilado; necesita Xcode.

## 2026-12-04 · SP-02 Control · Autenticación (compartido + Android)

**Análisis:** `routes/auth.js`, `routes/cuenta.js`, `middleware/auth.js`, `utils/claves.js` y los modelos `Usuario`/`Empresa` del backend de Control.

**Hecho**
- `core:network`: los 401 conservan `codigo` y `mensaje` (`AppError.NoAutorizado(codigo, mensaje)`).
- `apps/control/shared`: `AuthApi`, `SesionControl` (máquina de estados), `ReglasContrasena`, `mensajeDe`, 5 ViewModels. Se quitó la pantalla «hola» de Control.
- `apps/control/androidApp`: navegación por estado, 4 pantallas de sesión, pestañas de inicio, Perfil, bloqueo biométrico (`androidx.biometric` 1.4.0), íconos `material-icons-core`.
- `scripts/control-falso.js` (backend falso) y `scripts/backend-local.sh` (`adb reverse`).

**Problemas encontrados y resueltos**
- **API 37 bloquea `10.0.2.2`** (protección de red local; la petición sale y nunca llega, sin error claro). Se cambió el host local a `localhost` + `adb reverse`. Explica también la espera de ~20 s del SP-01.
- Campos de texto: el patrón `value`/`onValueChange` está obsoleto en Compose 1.13 → se migró a `TextFieldState`. Al migrar aparecieron 2 errores, corregidos y verificados en el emulador:
  - Escribiendo rápido se perdían letras («example.om»), porque el eco del ViewModel pisaba el campo.
  - El error del código 2FA se borraba solo, porque al limpiar el campo se volvía a llamar a `cambiarCodigo("")`.
- El diálogo biométrico no aparecía al volver de segundo plano: se pedía con la app detenida. Ahora se pide en `ON_RESUME`.

**Verificación**
- `./gradlew testAndroidHostTest assembleDebug`: BUILD SUCCESSFUL, **31 pruebas, 0 fallas**, 0 duplicados de iCloud.
- Emulador + backend falso: login normal, 2FA (incorrecto y correcto), primer acceso con la regla de contraseña en vivo, Perfil, contraseña actual incorrecta, reabrir en frío con la sesión guardada, cerrar sesión, bloqueo con PIN del equipo al abrir y al volver.
- Producción: una sola petición con una cuenta inexistente (`prueba.app@example.com`) → «Los datos de acceso no son correctos».

## 2026-12-06 · Mudanza del repo y revisión de Xcode
- Se movió toda la carpeta `~/Desktop/Avantcode` a `~/Projects/Avantcode` (fuera de iCloud). Cierra P8. `scripts/excluir-icloud.sh` ya no hace falta, pero no estorba.
- Verificación desde la nueva ruta: `testAndroidHostTest` + `assembleLocalDebug` de las dos apps → **31 pruebas, 0 fallas**.
- Xcode **no** quedó instalado: `xcode-select -p` sigue en CommandLineTools, no existe `/Applications/Xcode.app` y la descarga de App Store está detenida (`Xcode.appdownload`, 692 KB). P2 sigue abierto.
- Nota: `./gradlew allTests` incluye pruebas iOS y falla sin Xcode (`MissingXcodeException`); sin Xcode, usar `testAndroidHostTest`.

## 2026-12-06 · SP-03 Control · Hoy y marcaje (compartido + Android)

**Lo que se hizo**
- **Compartido:**
  - `JornadaApi` y los modelos de `/jornada/hoy` y `/jornada/marcar`.
  - `HoyViewModel`, con toda la lógica de la pantalla (botones, modo kiosco, QR, enlace, códigos de error, reloj del servidor).
  - `ProveedorUbicacion`, con la «mejor lectura» de la web. `claveDelQR`, copia exacta de la web. `BuzonEnlaces`.
  - `UbicacionIos` (Core Location) escrito, sin compilar todavía.
- **Android:**
  - GPS con `LocationManager`, sin Play Services.
  - Permiso de ubicación al marcar.
  - Lector de QR de Google (`play-services-code-scanner` 16.1.0).
  - Enlace `https://control.avantcode.mx/panel/marcar?k=…` que abre la app.
  - Pestaña Hoy completa.
- **`scripts/control-falso.js`:**
  - Jornada en memoria (hoy, marcar, aviso), con geocerca y QR de prueba.
  - `POST /api/falso/config` para probar los modos.

**Problemas encontrados y resueltos**
- **`equipo: "celular"` no se enviaba.** `jsonApi` tiene `encodeDefaults = false` y omite los valores por omisión. Se marcó con `@EncodeDefault` y lo cubre una prueba. Hay que revisar cualquier cuerpo futuro con valores por omisión que el servidor necesite.
- **Error de SP-02:** al cerrar sesión desde la pantalla de bloqueo, la biometría seguía activa. La siguiente entrada se bloqueaba, y sin huella ni PIN en el equipo la persona quedaba atorada. Corrección:
  - `RaizViewModel` apaga la biometría con cualquier pérdida de sesión.
  - El bloqueo solo se pide si el equipo puede autenticar.
  - Prueba de regresión agregada.
- **Tema:** el lima como texto (etiqueta de la pestaña activa) no se leía y la barra tenía tinte morado. Ahora `secondary` es negro, `secondaryContainer` es lima y los contenedores son blancos.
- **Pruebas del ViewModel:** `MockEngine` respondía en otro hilo y las aserciones llegaban antes. Ahora el motor usa el despachador de la prueba (`MockEngineConfig.dispatcher = Dispatchers.Main`).
- **Captura en blanco tras reinstalar en el emulador sin ventana:** es una superficie vieja de WindowManager, no un error de la app. Se resuelve abriendo la app en frío.

**Verificación**
- `./gradlew testAndroidHostTest assembleDebug :apps:control:androidApp:assembleProdRelease`: BUILD SUCCESSFUL, **57 pruebas, 0 fallas**.
- **Emulador, con el servidor falso:**
  - Aviso de ubicación, permiso negado («Abrir ajustes») y concedido.
  - Entrada en zona, descanso fuera de zona (823 m) y fin de descanso con el enlace del kiosco.
  - QR vencido (elige, error, descarta), lector de Google que abre y se cancela, y salida.
  - Jornada terminada y modo «solo kiosco».
  - El mensaje del último marcaje se borra al pasar a segundo plano.
- **APK de release (R8, 3.3 MB, sabor local):** login, aviso y entrada correctos. La serialización sobrevive a R8.

**Pendientes nuevos:** B1 (assetlinks / AASA), B2 (`metodo = 'app'`) y B3 (GPS falso), en el SP-03.

## 2026-12-06 · iOS al día (SP-01 a SP-03)

- Verificado: Xcode 27.2 (27B52), simulador iOS 27.2. Instalado `xcodegen` 2.49.
- Repo movido de `~/Desktop/Avantcode` a `~/Projects/Avantcode` (fuera de iCloud).
- `apps/control/iosApp` y `apps/academy/iosApp` con XcodeGen (`project.yml`); los `.xcodeproj` se ignoran en git.
- Control iOS: sesión, 2FA, contraseña, perfil, Face ID, pantalla Hoy, ubicación (Core Location), lector QR (VisionKit), enlaces (`.onOpenURL`).
- Academy iOS: pantalla «hola», conecta con producción.
- Pruebas: 57 en simulador iOS (`iosSimulatorArm64Test`) + XCUITest del flujo de jornada en verde.
- Errores resueltos: arquitectura x86_64 del simulador (`EXCLUDED_ARCHS`), `Tab` exige iOS 18 (se usa `.tabItem`), observador opcional sin restricción `AnyObject`.
- CI: el job de macOS ahora genera los proyectos y compila las dos apps sin firma.
- Falta (usuario): Team ID de Apple para Associated Domains; probar a mano 2FA, contraseña y Face ID en iOS.

## 2026-12-06 · SP-04 Registros, correcciones, avisos y PIN

- **Compartido:** `MisRegistros`/`Correccion`/`Aviso` + `JornadaApi` (mis-registros, correcciones) + `AvisosApi` + `AuthApi.cambiarPin`; `RegistrosViewModel`, `AvisosViewModel`, `PinViewModel`; textos (`fechaCorta`, `textoRango`, `haceCuanto`…); `destinoDe` (enlace del aviso → pestaña o panel web). 18 pruebas nuevas.
- **Android:** pestañas Registros y Avisos (con insignia), hoja de corrección (DatePicker / TimePicker), preferencias para administradores, «PIN del kiosco» en Perfil. Componentes con tono en `jornada/Tonos.kt`.
- **iOS:** `RegistrosView` (Form con Picker y DatePicker en la zona de la empresa), `AvisosView` (`.badge`), `PinView`, `Comun/Tonos.swift`. `InicioView` con `.id` por persona. XCUITest `FlujoRegistrosUITests` (2).
- **Servidor falso:** cuenta `admin@demo.mx`, historial de 2 semanas (un día sin salida, uno fuera de zona), correcciones, avisos, preferencias, PIN y `POST /api/falso/resolver`.
- **Error corregido (venía de SP-02):** el campo de texto perdía letras al escribir rápido (el eco atrasado del ViewModel pisaba lo escrito: «admin@demo.mx» → «adx»). Ahora se ignoran los ecos de cualquier texto enviado, en Android e iOS.
- **Incidente menor:** en una prueba se abrió la app de producción en lugar de la local y se envió un intento de login con una cuenta ficticia del servidor falso a producción (falló con «datos incorrectos»). Sin efecto; para probar, abrir siempre `mx.avantcode.control.local`.
- **Backend:** C1–C4 siguen propuestos; Avisos se consulta cada 2 min mientras no haya push.

## 2026-12-06 · Prueba de seguridad en iOS

- `ControlUITests/FlujoSeguridadUITests`: 2FA (código incorrecto y correcto) ✅, primer acceso con regla de contraseña y cambio desde Perfil con la actual equivocada ✅.
- Face ID: el simulador no tomó el registro por `notifyutil` y Xcode 27.2 no incluye la app Simulator (menú Features › Face ID). La app pidió el código del equipo, que es lo correcto sin rostro registrado. Pendiente en iPhone real; la prueba se salta con explicación.

## 2026-12-06 · Pruebas con el backend real y una empresa ficticia

- Entorno `scripts/pruebas-locales`: MySQL 8.4 en Docker (:3307, solo localhost), backend real de Control (:5200) y panel web (:1063) con `.env` local (claves generadas, sin SMTP, sin nada de producción).
- `sembrar-empresa.js` crea «Empresa Demo» con la API real (activación de `sistema`, sucursales con geocerca, turno, kiosco activo, 5 personas, 2FA activado por la API); solo pone contraseñas conocidas directo en la base.
- Android: todos los flujos en verde (ver SP-04). iOS: `FlujoEmpresaDemoUITests` (2) en verde.
- Hallazgos menores: concordancia «registrada» en mensajes del backend; botones de la hoja de corrección bajo el teclado en Android.

## 2026-12-06 · Documentación, hoja de corrección y SP-05 (kiosco nativo + app-config)

- **Docs:** README con la sección «Pruebas con el backend real (empresa ficticia)»; ESTADO con «Pendientes de tu lado» (P3–P10, B1–B3, C1–C4, texto «registrada»).
- **Android, hoja de corrección:** Cancelar / Enviar quedan fijos abajo y suben con el teclado (`imePadding` fuera del scroll); el error del formulario va junto a los botones. Probado en emulador con el teclado abierto.
- **SP-05 compartido:** `KioscoApi` con cliente propio (`Authorization: Kiosco`), `ModoKiosco` (llave en Keystore / Keychain), `KioscoViewModel`, `AppConfigApi` + `necesitaActualizar` (tolera que `/app-config` no exista). 10 pruebas nuevas (85 en total).
- **Android:** `KioscoPantalla` (QR con ZXing `core` 3.5.3, nueva dependencia), enlace en Entrar, salida con pulsación larga + confirmación, `ActualizarPantalla`.
- **iOS:** `KioscoView` (QR con CoreImage), `ActualizarView`, `VersionYKiosco` en la raíz; XCUITest `testModoKiosco`.
- **Script:** `scripts/pruebas-locales/nuevo-kiosco.js` imprime un código de activación nuevo.
- **Hallazgos corregidos:** el campo del código perdía letras (el ViewModel reescribía el texto mientras el teclado componía) el teclado numérico quedaba bajo el pliegue en teléfono vertical y, en iOS, la pulsación larga para salir no se disparaba dentro del ScrollView. `testModoKiosco` en verde.

## 2026-12-06 · Reorganización de docs, configuración de Claude Code y primer commit

- **Docs con una sola fuente por tema:**
  - Nuevos: `CLAUDE.md` (raíz, iOS y Android), `docs/ARQUITECTURA.md`, `docs/DISENO.md` y `docs/subplanes/_PLANTILLA.md`.
  - `ESTADO.md` con una sola tabla de pendientes.
  - `PLAN-MAESTRO.md` queda como visión y roadmap.
  - `HANDOFF.md` pasa a ser corto.
  - B1–B3 y T1 se agregan a `backend-changes/control.md`.
- **SP-05 recupera lo que SP-02 le había pasado:** modo oscuro, Inter y SSO. Se agrega la auditoría de diseño por pantalla.
- **Hallazgo:** los radios de esquina de la web (12/20/24/32) no coinciden con `RadiosAC` (8/12/20) → P11.
- **Claude Code:**
  - Skills del proyecto: `entorno`, `cerrar-tarea`, `auditar-pantalla` y `tokens-web`.
  - Skills externas: `swiftui-pro` y `modern-jetpack-compose` (MIT).
  - `.mcp.json` con `xcode` y `mobile-mcp` (versión fija 1.0.21).
  - Hook `bloquear-prod.py`, probado con 11 casos.
  - No se instaló `extract-design-system`: lee el sitio publicado con un navegador y aquí el código fuente de la web está en local.
- **Git:**
  - Primer commit en la rama `nativa` de `github.com/cris1059/apps`, con historia independiente de `main` (la versión Capacitor archivada).
  - 237 archivos.
  - Los secretos de `scripts/pruebas-locales/` y `local.properties` quedan fuera.
  - Cierra P3. Se abre P12 (CI en `nativa`).

## 2026-12-06 · CI en la rama `nativa`
- `ci.yml`: el disparo por push pasa de `main` a `nativa` (`main` es la versión Capacitor archivada). Los pull requests ya disparaban el CI hacia cualquier rama.
- Primer cambio con el flujo acordado: rama `ci/nativa` → pull request a `nativa`. Cierra P12. Se abre P13 (proteger `nativa`; requiere al administrador del repo).


## 2026-12-06 · SP-05 Tokens de la web (`/tokens-web`) y flujo de git
**Hecho**
- `/tokens-web`: un subagente con Sonnet comparó `sistema.css`, `control.css`, `tailwind.config.js` y los estilos de Academy contra `Tokens.kt`, los temas y las pantallas.
  - Los 13 colores `--ac-*` coinciden.
  - Las brechas quedan en `DISENO.md` y las decisiones en P11: colores de estado, radios, acentos, altura de botón, Inter y modo oscuro.
- `Tokens.kt`:
  - Nuevos `ColoresAC.exitoTexto`, `avisoTexto` y `errorTexto`.
  - Objeto nuevo `OpacidadesAC`: fondos de estado, superficie tenue y botón tenue.
- Pantallas sin colores ni opacidades sueltos:
  - Control Android: `Tonos.kt` y `KioscoPantalla.kt`.
  - Control iOS: `Tonos.swift`, `Componentes.swift`, `KioscoView.swift` y `HoyView.swift`, con `Color.acBlanco` y `Opacidad` en `Tema.swift`.
- Academy iOS: nuevo `Academy/Comun/Tema.swift`; `AcademyApp.swift` usa `Espacio`, `Radio` y `Color.ac*`.
- Accesibilidad: el botón «Corregir» de `RegistrosView.swift` pasa de 36×36 a 44×44.
- Nueva skill `/subir-cambios`: rama → commit → push → pull request a `nativa`, solo cuando la invoca el usuario (`disable-model-invocation`). `HANDOFF.md` ya no propone el flujo.

**Problemas y solución**
- El subagente reportó que `--ac-track-*` no existe en la web. Sí existe, en `estilos/demo/panel.css`. Se verificó a mano antes de corregir los docs: los reportes de subagentes se revisan.
- `DISENO.md` decía que la web no tiene colores de estado: sí los tiene en `control.css`. Se corrigió.

**Verificación**
- `./gradlew testAndroidHostTest` → 85 pruebas, 0 fallas.
- `./gradlew iosSimulatorArm64Test` → 85 pruebas, 0 fallas.
- `./gradlew :apps:control:androidApp:assembleLocalDebug` → BUILD SUCCESSFUL.
- `BuildProject` (MCP de xcode), «Control Local» y «Academy Local» → sin errores ni advertencias.
- `xcodegen` en Academy.
- `FlujoEmpresaDemoUITests` contra el backend real → 3/3, incluido `testModoKiosco`.

## 2026-12-06 · SP-05 auditoría de diseño y accesibilidad de todas las pantallas
**Hecho**
- `/auditar-pantalla` en Entrar · Dos pasos · Contraseña, Hoy, Registros, Avisos e Inicio, Perfil · PIN · Bloqueo y Kiosco · Actualizar (diagnóstico y aplicación con subagentes Sonnet en paralelo; el principal hizo la base común y la integración).
- Base común: `Titulo` (encabezado), `BotonReintentar` (44 pt / 48 dp), fila `Registro` que se lee de una vez, `formatoHora` (12/24 h del sistema), distancia «a N m», `TextosComunes.kt`, token `OpacidadesAC.deshabilitado`.
- Textos de todas las pantallas en `shared` (`TextosSesion`, `TextosHoy`, `TextosRegistros`, `TextosAvisos`, `TextosPerfil`, `TextosKiosco`).
- Decisiones aplicadas: jalar para recargar en las dos plataformas con error visible sobre los datos; Atrás vuelve a Hoy; privacidad en apps recientes; distancia y más reciente arriba; lápiz oculto en marcajes de más de 31 días; hora del sistema; ícono QR propio; rol en Perfil; «Primero crea una contraseña»; QR caducado sin red se oculta; inactividad doble con lector de pantalla; kiosco exento de versión mínima; `TextFieldState` para el motivo.
- Altas corregidas: scroll compartido entre pestañas, interruptores sin nombre, hora 9:00 que no se enviaba, hoja que se cerraba a medio envío, kiosco ancho sin scroll, carrera `entrar()`/inactividad.

**Problemas y solución**
- Con la hora en 12 h y el lápiz, la fila de marcaje partía el lugar palabra por palabra: el estado pasó debajo.
- `PullToRefreshBox` dentro del `verticalScroll` de `InicioPantalla` no recibe el gesto: lo pone `InicioPantalla` por pestaña, con indicador solo para el gesto.
- La cortina de privacidad de iOS en `.inactive` tapaba «¿Guardar contraseña?» y Face ID; las pruebas de interfaz tardaban 3-4 veces más y fallaron 2. Ahora solo en `.background`.
- `FLAG_SECURE` ponía en negro las capturas de verificación: solo en compilaciones no depurables.
- `LectorQR.swift` no importaba `ControlKit`.

**Verificación**
- `./gradlew testAndroidHostTest` → 107 pruebas, 0 fallos. `iosSimulatorArm64Test` en verde.
- `:apps:control:androidApp:installLocalDebug` OK; Xcode `BuildProject` (Control con pruebas y Academy) sin errores ni advertencias nuevas.
- mobile-mcp en el emulador: Hoy, Registros (hoja de corrección), Avisos, Perfil, Atrás → Hoy, jalar para recargar, letra 1.3, kiosco horizontal con scroll y salida por pulsación larga.
- `FlujoEmpresaDemoUITests` contra el backend real: 3/3 (`** TEST SUCCEEDED **`).

## 2026-12-06 · SP-05 íconos, marca ΛVΛNT y tipografía
**Hecho**
- Íconos a partir del logo oficial del sistema interno (`sistemaavantcodev2/frontend/public/icon-512.png`):
  - Control: propuesta B, fondo oscuro con anillo lima.
  - Academy: propuesta A, blanco con morado.
  - Android con adaptive icon; iOS con `AppIcon`.
  - Generador: `scripts/iconos/generar-iconos.swift`.
- Marca como `Marca.jsx`: logo + «ΛVΛNTCONTROL» / «ΛVΛNTACADEMY».
  - Constantes en `core:designsystem/Marca.kt`; componente `Marca` en las dos plataformas y en las dos apps.
  - Se usa en el inicio de sesión, la carga, Dos pasos, Contraseña, la activación del kiosco, la cortina de privacidad y la pantalla «hola» de Academy.
- Inicio de sesión de Control con panel oscuro: marca, píldora «Asistencia de tu equipo» y frase «Tu jornada, / en orden.».
  - Frase de Academy, lista para su inicio de sesión: «Aprende hoy, avanza siempre.».
  - El usuario confirmó las dos frases.
- Inter (texto) e Inter Tight (títulos) empaquetadas en las dos apps, con sus licencias OFL en `docs/licencias/`.
  - Tipografía de Material en `TemaAC.kt`; `Font.ac` en iOS.
  - Tokens nuevos: `OpacidadesAC.textoTenueOscuro` y `vidrioOscuro`.

**Problemas y solución**
- Sobre el panel oscuro, la hora y la batería salían oscuras.
  - Android: íconos claros solo mientras se ve el panel (`DisposableEffect`).
  - iOS: esquema oscuro en esa pantalla, con el texto de los campos y el teclado fijos en claro.
- iOS: el fondo del panel dentro del `ScrollView` no llegaba bajo la barra de estado.
  - Ahora el fondo de la pantalla pinta esa franja.
  - El degradado pasó a vertical para que no se note la unión.
- Android ponía un espacio entre «ΛVΛNT» y el producto; la web lo escribe junto. Se quitó.
- VoiceOver leía «Tu jornada,, en orden.». Ahora la frase lleva una sola etiqueta.
- `testEmpleadoConCorreccionAprobada` falló una vez: el toque en la pestaña Registros no llegó y la prueba siguió en Hoy. Sola pasó, y la corrida completa siguiente dio 3/3. Queda como intermitente.

**Verificación**
- `./gradlew testAndroidHostTest` → 107 pruebas, 0 fallos.
- `:apps:control:androidApp:installLocalDebug` y `:apps:academy:androidApp:assembleLocalDebug` OK.
- `xcodebuild` de «Control Local» y «Academy Local» → BUILD SUCCEEDED.
- Emulador y simulador:
  - Inicio de sesión de Control con el panel.
  - «Hola» de Academy.
  - Íconos en la pantalla de inicio.
  - Texto escrito en el campo de correo (iOS).
  - Etiquetas y áreas táctiles de 44 pt o más (mobile-mcp).
- `FlujoEmpresaDemoUITests` contra el backend real → 3/3 (`** TEST SUCCEEDED **`) en la segunda corrida.

## 2026-12-06 · SP-05 aviso de contraseña cambiada en Perfil
**Hecho**
- Al guardar la contraseña desde Perfil, Perfil muestra el mensaje de la web, con tono de éxito, y el lector de pantalla lo anuncia:
  - Si la persona ya tenía contraseña: «Listo: tu contraseña cambió…».
  - Si entraba solo desde Mi AvantCode: «Listo: ya puedes entrar también con tu correo…».
- El aviso se borra al salir de la pestaña o al cerrar sesión.
- Compartido:
  - `ContrasenaUi.aviso`.
  - `PerfilViewModel.aviso`, con `mostrarAviso` y `descartarAviso`.
  - `tituloContrasena` y `subtituloContrasena` reciben `pideActual`. Quien no tiene contraseña ve «Crear contraseña» y el texto de `MiCuenta.jsx`; el cambio dice «Al cambiarla se cierran tus sesiones en otros dispositivos.».
- Prueba nueva: `ContrasenaViewModelTest` (4). `FlujoSeguridadUITests.testPrimerAccesoYCambioDeContrasena` ahora revisa el aviso y que se borre.

**Problemas y solución**
- Android: al volver del formulario, Inicio regresaba a la pestaña Hoy porque salía de la composición. `SesionActiva` ahora lo envuelve en un `SaveableStateHolder`.
- El agente de mobile-mcp no arrancó en el simulador iOS. Se verificó con el XCUITest.

**Verificación**
- `./gradlew testAndroidHostTest` → 111 pruebas, 0 fallos.
- `installLocalDebug` OK; `xcodebuild` «Control Local» → BUILD SUCCEEDED.
- Emulador con `control-falso.js`: cambiar la contraseña regresa a Perfil con el aviso, y el aviso se va al cambiar de pestaña.
- `FlujoSeguridadUITests/testPrimerAccesoYCambioDeContrasena` contra `control-falso.js` → `** TEST SUCCEEDED **`.
- Después se volvió a levantar el backend real (`entorno.sh arriba`).

## 2026-12-11 / 2026-12-12 · SP-05 backend de la app, sesión larga, cola sin conexión y P11
**Hecho**
- Decisiones del usuario: terminar Control antes de Academy; P7 (sin conexión → «en revisión»), P11 (las apps siguen a la web; solo tema claro en la beta); 60 días de sesión en la app y 72 h para marcar sin conexión; validar/rechazar en el panel y avisos al administrador; confirmación al cerrar sesión con pendientes.
- Backend (rama local `app-nativa/control` de `web/avantcode-control`, sin commit): C1 renovación y salida, C2 `id_cliente`, C3 sin conexión, C4 registro de push, C6 `app-config`, C8 revisar marcajes (`validado` / `rechazado`), C9 avisos nuevos, B2 `metodo = 'app'`, B3 GPS falso, T1. Contrato en `backend-changes/control.md`; resumen para el usuario en un documento compartido (enlace en ESTADO).
- App, compartido + Android + iOS: `RenovacionSesion`, `ColaMarcajes`, `MonitorRed`, `RegistroPush` con `SinPush`, `ubicacion_simulada`, «Pendiente de enviar» / «En revisión» / «Rechazado» con «Pedir corrección», confirmación al cerrar sesión con pendientes.
- Diseño P11: colores de estado de `control.css`, radios 12/20/24/32, `AlturasAC` (52 / 64) y solo tema claro (Control y Academy).
- Prueba de interfaz nueva: `FlujoEmpresaDemoUITests.testMarcajesRechazados`.

**Problemas y solución**
- La Mac (8 GB) se quedó sin memoria con emulador + simulador + Docker + Gradle: el emulador se caía y mobile-mcp no arrancaba en iOS. Se verificó una plataforma a la vez; en iOS con el XCUITest. Trampa anotada en `CLAUDE.md`.
- Sin red, Hoy mostraba el error rojo de recarga junto al aviso «quedó guardado»: al encolar se quita el error (prueba nueva).
- `svc wifi disable` no corta el backend local por `adb reverse`: hay que quitar el reverse y apagar wifi y datos.
- Con datos de prueba apareció una jornada de 127 h (jornada abierta del 6 dic + rechazo de la entrada del 11 dic). Queda como decisión P16.

**Verificación**
- `./gradlew testAndroidHostTest` → 155 pruebas, 0 fallos. `./gradlew iosSimulatorArm64Test` → OK.
- `:apps:control:androidApp:assembleLocalDebug` y `xcodebuild` «Control Local» / «Academy Local» → OK.
- Backend probado con curl contra :5200 (Empresa Demo): renovación y reuso, idempotencia, errores de sin conexión, validar/rechazar con permisos, avisos; `npm run build` del panel OK.
- Emulador contra el backend real (empleado1): rechazados en Hoy y Registros, «Pedir corrección» (48 dp) abre la hoja, marcaje sin red → pendiente, confirmación «Tienes 1 marcaje sin enviar…», envío al volver la red → «En revisión».
- `FlujoEmpresaDemoUITests/testMarcajesRechazados` contra el backend real → `** TEST SUCCEEDED **`; capturas revisadas (Hoy, Registros, Perfil).

## 2026-12-15 / 2026-12-16 · SP-06B diseño, UX y paridad con la web (pasos 1 a 7)
**Hecho**
- Plan del SP-06B con decisiones del usuario: osmdroid en Android (D1), violeta para información (D3), actividades en Hoy (D4), admin con Por resolver, Equipo hoy y «Más en la web» (D7), presionado lima en toda la app (D9), relojes con personalidad con Carátula gris por omisión (D10) y lo que se toma de una guía de UI (D11).
- Paso 1, sistema visual (tokens, `BotonAC` / `EstiloBotonAC`, insignias, cifras). Paso 2, distribución de Hoy, Registros, Avisos y Perfil. Paso 3, dos pasos y permisos en Perfil. Siete estilos de reloj con barra de jornada.
- Paso 4: mapa «Mi ubicación» en Hoy, aviso y confirmación fuera de zona, detalle del marcaje.
- Paso 5: pestaña Equipo para quien gestiona (Por resolver y Equipo hoy), sin endpoints nuevos.
- Paso 6: actividades en Hoy (Empezar, Enviar a revisión, Ver todas) y rango libre en Registros (hasta 62 días). Propuesta C12 en `backend-changes/control.md`.
- Paso 7 (E1 a E13): vibración, escala al presionar, esqueletos, deslizar avisos para marcarlos leídos, avisos por «Hoy» / «Anteriores» con fechas legibles, banner de ubicación, confirmación de salida siempre, contraste de Tinta, flechas en Perfil, botones y notas a todo el ancho, cifras de igual altura.
- `sembrar-empresa.js`: historial de empleado1 relativo a hoy, PIN del kiosco y 3 actividades.

**Problemas y solución**
- Un agente del paso 7 se cortó por el límite de uso y dejó Android sin compilar (imports, `@Composable` duplicado, `EsqueletoLista` inexistente). Se corrigió y se terminó.
- El HANDOFF no se actualizó entre pasos; se reescribió a mitad del paso 7 para no perder el hilo.
- iOS: el error del rango quedaba tapado por el botón fijo; «Listo» de actividades y «Ver ubicación» de Equipo medían menos de 44 pt. Corregido.
- mobile-mcp mostró capturas y árbol atrasados en el simulador; se verificó con `xcrun simctl io screenshot`.
- El teclado del emulador duplica letras con mobile-mcp: se escribe con `adb shell input text`.

**Verificación**
- `./gradlew :apps:control:shared:testAndroidHostTest --rerun` → 241 pruebas, 0 fallos (más 9 de `core`).
- `:apps:control:androidApp:assembleLocalDebug` → OK.
- Emulador Android con el backend real (empleado1 y admin): pasos 1 a 7; nada aprobado ni rechazado.
- Simulador iOS con el backend real (empleado1 y admin): pasos 4 a 7; nada aprobado ni rechazado.
- `FlujoEmpresaDemoUITests` (4) contra el backend real → `** TEST SUCCEEDED **`.

## 2026-12-16 · SP-06B cierre: decisiones P27, P28, D5 y lima en el diálogo de salida
**Hecho**
- P27: `detalleUbicacion(deOtraPersona)` y `etiquetaMapaDetalle`: desde Equipo el detalle dice «Distancia a la zona» (y «la zona» / «su lugar» para el lector de pantalla). Android y iOS pasan `deOtraPersona` desde Equipo.
- P28: `METODO_CORRECCION`, `esCorreccionSinUbicacion` y `etiquetaEstadoMarcaje`: una corrección aprobada sin ubicación ya no dice «En su zona» ni muestra distancia, ni en el detalle ni en las listas (Hoy, Registros y línea de tiempo).
- D5 / C9: «Compartir el periodo» en Registros como texto (`textoCompartirPeriodo`, `RegistrosUi.textoParaCompartir`): rango, resumen y una línea por jornada agrupada por semana, sin datos de la persona. Android con `Intent.ACTION_SEND`, iOS con `ShareLink`.
- Android: `VarianteBoton.Texto` y `colorTextoReposo` en `BotonAC`; los botones del diálogo «¿Cerrar sesión?» se ponen en lima al presionar.
- C12 aprobado por el usuario: se programa con el despliegue del backend. P29 sigue pendiente para antes de publicar. SP-06B cerrado.

**Problemas y solución**
- `testDosPasosConCodigoReal` falló dos veces seguidas (Hoy no apareció; luego «Verificar» ya no existía) con el simulador lento recién apagado el emulador. No toca código cambiado; pasó al tercer intento. Anotado como trampa en `apps/control/iosApp/CLAUDE.md`.

**Verificación**
- `./gradlew :apps:control:shared:testAndroidHostTest` → 244 pruebas, 0 fallos. `:apps:control:androidApp:assembleLocalDebug` → OK.
- Emulador (empleado1): «Compartir el periodo» abre la hoja del sistema con el texto; la corrección del 14 dic sin «En su zona» en lista y detalle; «Cancelar» del diálogo de salida en lima al presionar.
- `xcodebuild` «Control Local» → BUILD SUCCEEDED. Simulador (admin): `ShareLink` con el texto (copiado y revisado con `simctl pbpaste`); detalle desde Equipo con «Distancia a la zona».
- `FlujoEmpresaDemoUITests`: 3/4 en la corrida completa y `testDosPasosConCodigoReal` aparte → `** TEST SUCCEEDED **` al tercer intento.

## 2026-12-16 · SP-06B lima en más diálogos de Android
**Hecho**
- A pedido del usuario, el diálogo de validar o aprobar de Equipo y los selectores de fecha y hora de la corrección usan `BotonAC` con `VarianteBoton.Texto`: lima al presionar, como el resto de la app. En Equipo, «Validar» o «Aprobar» muestra el progreso con `cargando`.

**Problemas y solución**
- Ninguno.

**Verificación**
- `:apps:control:androidApp:assembleLocalDebug` → OK.
- Emulador: «Aceptar» del selector de fecha y «Cancelar» del de hora (empleado1) y «Cancelar» del diálogo «Validar este registro» (admin) en lima al presionar. No se validó nada.

## 2026-12-16 · SP-06B lima en los diálogos restantes y reloj de hora con la marca
**Hecho**
- A pedido del usuario: el diálogo «¿Marcar fuera de tu zona?» de Hoy y el de salir del kiosco usan `BotonAC` con `VarianteBoton.Texto`. Ya no queda ningún `TextButton` en Android.
- El selector de hora de la corrección usa `coloresReloj()` (`TimePickerDefaults.colors`): hora y a. m./p. m. elegidos en lima con texto negro y el resto en gris, sin el lila de Material.

**Problemas y solución**
- En Material 3 1.5.0 los parámetros de `TimePickerDefaults.colors` para lo no elegido no llevan «Unselected» (`clockDialContentColor`, `periodSelectorContainerColor`, `timeSelectorContainerColor`…). Se sacaron de la clase compilada.

**Verificación**
- `:apps:control:androidApp:assembleLocalDebug` → OK.
- Emulador (admin): selector de hora con lima en la hora y en a. m.; «¿Marcar fuera de tu zona?» con una ubicación a 10 km (`adb emu geo fix`) y «Cancelar» en lima al presionar; no se marcó nada (el admin sigue en descanso). El diálogo de salir del kiosco compila con el mismo componente, pero no se vio en pantalla (hace falta activar el modo kiosco).
- El admin aceptó en el emulador el aviso «Antes de tu primer registro» para poder marcar.

## 2026-12-27 · SP-06 TalkBack en contraseña y PIN, nombre bajo el ícono y propuesta C13
**Hecho**
- Android: `Campo` manda puntos a accesibilidad (`editableText`) mientras el secreto está oculto. Al tocar el ojo entrega el texto.
- El ojo de los campos de PIN dice «Mostrar PIN» / «Ocultar PIN» en las dos plataformas (`etiquetaOjo` en `TextosSesion.kt`).
- P21: «Control» bajo el ícono también en Android (`nombre_icono` en `MainActivity`). El nombre completo se cortaba a «AvantCode C…»; se conserva en los ajustes del sistema y en la tienda.
- P16: propuesta C13 en `backend-changes/control.md`, por aprobar. No se tocó el backend.
- PR #6 fusionado en `nativa` por el usuario. Su CI había fallado por un 429 de Maven Central; pasó al relanzarlo.

**Problemas y solución**
- TalkBack decía el texto real al escribir, borrar y mover el cursor («Demo993. End of field»). `OutlinedSecureTextField` (Compose 1.13.1) solo tapa lo que dibuja. El campo de contraseña de Wi-Fi de Android dice «Bullet» en los mismos pasos.
- `FlujoRegistrosUITests` estaba desactualizada y falló varias veces antes de pasar: «¿Guardar contraseña?» tapaba la pantalla, el motivo de la corrección quedó bajo el botón fijo de SP-06B y, con la Mac cargada, se perdían toques. Se arreglaron las pruebas, no la app (`descartarGuardarContrasena` y `enfocarYEscribir` en `Ayudas.swift`).

**Verificación**
- `testAndroidHostTest` → 245 de Control + 9 de `core`, 0 fallos. `:apps:control:androidApp:assembleLocalDebug` → OK.
- Emulador con TalkBack y `control-falso.js`: en el inicio de sesión dice «Bullet» y «Bullet deleted»; en la hoja del PIN el árbol de accesibilidad solo tiene puntos. Entrar y guardar el PIN funcionan con el valor real.
- iPhone 18 Pro (simulador): `testPrimerAccesoYCambioDeContrasena` en verde a la primera; `FlujoRegistrosUITests` 2/2 (con las etiquetas del ojo) después de arreglar las pruebas.
- Sin probar: guardar y rellenar con un gestor de contraseñas real (en el código de Compose usa un campo aparte, `fillableData`), el teclado del kiosco con TalkBack y la app en un teléfono real.

## 2026-12-29 · SP-06 Pruebas de iOS pendientes y corrección de docs
**Hecho**
- Se corrieron las dos pruebas que faltaban tras el cambio del 2026-12-27: `iosSimulatorArm64Test` y `FlujoEmpresaDemoUITests`.
- `FlujoEmpresaDemoUITests` inicia sesión con `enfocarYEscribir`, como `FlujoRegistrosUITests`.
- `ESTADO.md` (fila de SP-01: el CI ya corre), `HANDOFF.md` y el README de pruebas locales corregidos.

**Problemas y solución**
- Primera corrida, 2 de 4: la siembra era del 15 de diciembre y Registros solo muestra 14 días, así que no había corrección aprobada ni rechazados. Se agregó por la API local el mismo historial ficticio con fechas del 27 y 28, sin borrar la base.
- Segunda corrida (solo esas dos): `testMarcajesRechazados` falló porque «Correo» perdió el foco. Se arregló la prueba, no la app.

**Verificación**
- `iosSimulatorArm64Test` → 245 de Control + 9 de `core`, 0 fallos.
- `FlujoEmpresaDemoUITests` (iPhone 18 Pro, backend local) → 4/4 en la tercera corrida.
