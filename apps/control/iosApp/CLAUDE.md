# iOS · Control (SwiftUI)

- **Deployment target: iOS 17.0** (`project.yml`). Una API más nueva va dentro de `if #available`. `swiftui-pro` asume iOS 27 por omisión: aquí manda el 17.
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

## Pruebas de interfaz (`ControlUITests/`)
- `FlujoJornadaUITests`, `FlujoRegistrosUITests` y `FlujoSeguridadUITests` corren contra `control-falso.js`.
- `FlujoEmpresaDemoUITests` (incluye `testModoKiosco`) corre contra el backend real. El comando está en `scripts/pruebas-locales/README.md`.
