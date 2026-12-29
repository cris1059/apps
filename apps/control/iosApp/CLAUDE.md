# iOS · Control (SwiftUI)

- **Deployment target: iOS 17.0** (`project.yml`). Una API más nueva va dentro de `if #available`. `swiftui-pro` asume iOS 27 por omisión: aquí manda el 17.
- `swiftui-pro` pide evitar UIKit y un tipo por archivo. Aquí se usa UIKit donde SwiftUI no alcanza (`UITextField.appearance()`, `DataScannerViewController`), y `Comun/Flujo.swift` agrupa sus tres tipos a propósito: no lo marques como error.
- El `.xcodeproj` se genera con XcodeGen y no se versiona. Si cambias `project.yml`, corre `xcodegen`.
- El framework `ControlKit` (KMP) se integra con la fase `embedAndSignAppleFrameworkForXcode`. Sin CocoaPods ni SPM.
- Esquemas: «Control» (prod) y «Control Local» (:5200). **Para probar, siempre «Control Local».**
- Tokens: `Comun/Tema.swift` (`Color.ac*`, `Opacidad`, `Espacio`, `Radio`), que lee `ColoresAC` / `OpacidadesAC` / `EspaciadoAC` / `RadiosAC` de `core:designsystem`. Academy iOS tiene su propio `Academy/Comun/Tema.swift` con el mismo patrón. Si falta un token en `Tema.swift`, agrégalo ahí; no uses `.white`, `Color(red:…)` ni `opacity(0.x)` en las vistas.

## Patrones
- Los ViewModels son los compartidos de Kotlin y se exponen con SKIE. Se obtienen de `ControlViewModels.shared`.
- `Comun/Flujo.swift`:
  - `Pantalla<VM, UI>` publica un ViewModel y su `StateFlow`. Lo crea la pantalla dueña con `@StateObject` y las hijas lo reciben con `@ObservedObject`.
  - `Observado<T>` publica un `StateFlow` suelto.
  - `ObservadoOpcional<T>` publica un `StateFlow<T?>`. Con texto usa `ObservadoOpcional<String>`, no `NSString`.
- Llama a `raiz()` una sola vez: cada llamada crea otro ViewModel. Pasa `p.vm` a las vistas hijas, como en `VersionYKiosco`.
- Componentes comunes en `Comun/` (`PantallaFormulario`, `Tonos.swift`). Reúsalos antes de crear otros.
- `InicioView` lleva `.id` por persona, para que el estado no pase de una sesión a otra.

## Trampas
- `onLongPressGesture` dentro de un `ScrollView` no se dispara. Usa `simultaneousGesture(LongPressGesture(minimumDuration: 1))`.
- `Tab` exige iOS 18: usa `.tabItem`.
- El simulador es solo arm64 (`EXCLUDED_ARCHS` para x86_64).
- Xcode 27.2 no trae la app Simulator: Face ID no se puede registrar. Se prueba en un iPhone real (pendiente P9).
- El simulador no tiene cámara: el lector QR (`DataScannerViewController`) se prueba en un equipo real.
- `mobile-mcp` deja corriendo su agente de pruebas (`com.mobilenext.devicekit-iosUITests.xctrunner`) en el simulador y choca con los XCUITest. Antes de correr las pruebas de interfaz: `xcrun simctl terminate <simulador> com.mobilenext.devicekit-iosUITests.xctrunner`.
- `testDosPasosConCodigoReal` falla a veces si el simulador va lento (Docker + Gradle o el emulador recién apagado): el código TOTP se calcula antes de escribirlo y puede caducar, o el envío automático gana al toque de «Verificar». Repite solo esa prueba (`-only-testing:.../testDosPasosConCodigoReal`) antes de buscar un error en la app.
- Si `testModoKiosco` falla a la mitad, la app queda en modo kiosco (la llave se guarda) y las demás pruebas no encuentran «Correo». Se arregla con una corrida en la que el kiosco termine, o saliendo del kiosco a mano.
- Al entrar, iOS ofrece «¿Guardar contraseña?» porque los campos declaran usuario y contraseña. Las pruebas lo descartan con `descartarGuardarContrasena`.
- La cortina de privacidad (`ControlApp.swift`) solo se muestra en `.background`. En `.inactive` tapaba los avisos del sistema y volvía lentas e inestables las pruebas de interfaz.
- Las horas que ve la persona pasan por `TextosJornadaKt.formatoHora(hhmm:de24: usa24Horas)`.
- Fuentes: usa `.font(.ac(.estilo, .peso))` (Inter / Inter Tight empaquetadas, escalan con Dynamic Type), no `.font(.title)` a secas. Barras y pestañas las configura `AparienciaBarras.configurar()`.
- `PantallaFormulario(panel: true)` pide `.preferredColorScheme(.dark)` para que la hora y la batería salgan claras sobre el panel. Por eso los campos fijan su color de texto (`acTexto`) y el teclado es claro (`UITextField.appearance().keyboardAppearance`). Un color del sistema (`.primary`, `Color(.label)`) en esa pantalla se vería blanco.
- Un fondo con `ignoresSafeArea` dentro de un `ScrollView` no llega bajo la barra de estado: pinta esa franja con el fondo de la pantalla, fuera del `ScrollView`.

## Pruebas de interfaz (`ControlUITests/`)
- `FlujoJornadaUITests`, `FlujoRegistrosUITests` y `FlujoSeguridadUITests` corren contra `control-falso.js`.
- `FlujoEmpresaDemoUITests` (incluye `testModoKiosco`) corre contra el backend real. El comando está en `scripts/pruebas-locales/README.md`.
- Escribe con `enfocarYEscribir` y descarta el aviso de contraseña con `descartarGuardarContrasena` (`Ayudas.swift`). Compila antes con `build-for-testing` y corre con `test-without-building`: compilar y probar a la vez vuelve lento el simulador y se pierden toques.
