# SP-05 · Control · Kiosco nativo, app-config, offline y push

**Objetivo:** cerrar lo que le falta a Control para la beta.
- **Modo kiosco nativo:** una tableta de la sucursal hace lo mismo que `control.avantcode.mx/kiosco`.
  - Se activa con el código de «Kioscos y dispositivos».
  - Muestra la hora y el QR temporal que cambia cada 30 s.
  - Cada persona marca con su número de empleado y su PIN.
- **`app-config` / versión mínima:** la app puede pedir que se actualice cuando el servidor lo indique.
  - Tolera que el endpoint todavía no exista (C6): si responde 404 o falla, no bloquea nada.
- **Cola offline** (bloqueada): espera la decisión P7 y los cambios de backend C2–C3.
- **Push** (bloqueado): espera C4–C5 y las cuentas de Firebase / APNs (P10).
- **Diseño, íconos y accesibilidad:** revisión final de cada pantalla antes de SP-06.

**Criterio de terminado:** el kiosco y la versión mínima están probados en Android e iOS contra el backend local (empresa ficticia, ver el README). Offline y push quedan en su propio bloque cuando se destraben.
**Estado:** 🟡 Kiosco nativo, app-config, auditoría de pantallas, íconos y marca ✅ en compartido + Android + iOS. Offline y push bloqueados.

## Lo que dice el backend
Fuentes: `routes/kiosco.js`, `utils/kiosco.js`. Web: `paginas/Kiosco.jsx`.

| Endpoint | Respuesta | Notas |
|---|---|---|
| `POST /kiosco/activar` `{codigo}` | `{llave, kiosco{nombre, sucursal, empresa}}` | Código de 8 caracteres, un solo uso, vence en 24 h (`CODIGO`). La llave solo se entrega una vez |
| `GET /kiosco/estado` (`Authorization: Kiosco <llave>`) | `{kiosco, sucursal{nombre, zona}, empresa, ahora, qr, qr_cada_ms}` | Si el kiosco se desactivó: 401 `KIOSCO_INACTIVO` → volver a pedir código |
| `POST /kiosco/identificar` `{numero, pin}` | `{persona{nombre}, siguientes[]}` | `PIN`, `PIN_BLOQUEADO` (5 intentos → 15 min), `SIN_PIN`, `SOLO_APP`, `SIN_REGISTRO` |
| `POST /kiosco/marcar` `{numero, pin, tipo}` | 201 `{mensaje}` | `ORDEN`, `JORNADA_TERMINADA`. Ubicación fija de la sucursal |
| `GET /app-config` (C6, propuesto) | `{version_minima{ios, android}, flags, mensaje?}` | Aún no existe: la app lo ignora si falla |

Límite: 40 peticiones por minuto por IP en `/kiosco`.

## Decisiones
- **La llave del kiosco** va en `AlmacenSeguro` (Keystore / Keychain) con la clave `control.kiosco`, nunca en Preferencias. Usa su propio cliente HTTP con el esquema `Kiosco`.
- **Entrar al modo kiosco:** desde la pantalla de Entrar, con el enlace «Usar este equipo como kiosco». Solo se puede sin sesión abierta, así que la tableta no guarda la sesión de nadie.
- **Salir del modo kiosco:**
  - Se mantiene presionada la marca y luego se confirma.
  - Al salir se borra la llave; para volver a activarlo hace falta un código nuevo.
  - Para que el personal no pueda salir de la app, se recomienda la fijación de pantalla del sistema: *Fijar app* en Android y *Acceso guiado* en iOS.
- **Inactividad:** igual que la web. A los 30 s sin actividad vuelve al inicio, y 5 s después de marcar. El PIN no queda en memoria.
- **Hora:** la del servidor (se calcula el desfase con `ahora`), en la zona de la sucursal.
- **QR:** `<panel>/panel/marcar?k=<qr>`, el mismo enlace que la web; la app del empleado ya lo abre (SP-03). Se recarga cada 25 s.
  - Android: ZXing `core` dibuja la matriz.
  - iOS: `CIQRCodeGenerator`.

## Checklist

### Compartido ✅
- [x] Modelos y `KioscoApi` (`activar`, `estado`, `identificar`, `marcar`), con su propio cliente HTTP (`Authorization: Kiosco …`).
- [x] `ModoKiosco`: llave en almacén seguro (`control.kiosco`); estado APAGADO · ACTIVANDO · ACTIVO.
- [x] `KioscoViewModel`: activación, número → PIN → elegir → listo, inactividad (30 s / 5 s), PIN borrado tras marcar, `KIOSCO_INACTIVO` → pide código nuevo, hora del servidor en la zona de la sucursal.
- [x] `AppConfigApi` + `necesitaActualizar` (1.10 > 1.9; texto raro o 404 no bloquean) + `RevisarVersion`; `RaizViewModel.actualizar`.
- [x] Pruebas: `KioscoViewModelTest` (7), `AppConfigTest` (3).

### Android ✅
- [x] `kiosco/KioscoPantalla.kt`: activación; pantalla en dos columnas (tableta) o teclado arriba y QR abajo (teléfono); QR con ZXing; pantalla siempre encendida; Atrás no saca del kiosco.
- [x] «Usar este equipo como kiosco» en Entrar; salir manteniendo presionada la marca + confirmación; `ActualizarPantalla` (Google Play).

### iOS ✅
- [x] `Kiosco/KioscoView.swift`: lo mismo en SwiftUI (QR con CoreImage, `TimelineView` para el reloj, `isIdleTimerDisabled`), `ActualizarView`.
- [x] XCUITest `FlujoEmpresaDemoUITests.testModoKiosco` contra el backend real.

### Pendiente en este bloque
- [x] `/tokens-web`: comparar los tokens de la web con `Tokens.kt`. Brechas en `docs/DISENO.md`; decisiones en P11.
- [x] Quitar los valores sueltos que no requieren decisión: textos y opacidades de estado, blanco, superficie tenue y tema de Academy iOS.
- [x] Íconos de la app (Control y Academy) con la marca: adaptive icon en Android y AppIcon en iOS. Control: propuesta B (fondo oscuro, anillo lima); Academy: propuesta A (blanco, morado). Generador: `scripts/iconos/generar-iconos.swift`.
- [x] Marca «ΛVΛNTCONTROL» / «ΛVΛNTACADEMY» (como `Marca.jsx` del sistema interno) e inicio de sesión con panel oscuro y frase.
- [x] `/auditar-pantalla` en cada pantalla de Control (diseño nativo, tokens y accesibilidad: TalkBack / VoiceOver, letra grande, contraste, áreas táctiles), en este orden:
  - [x] Entrar · Dos pasos · Contraseña
  - [x] Hoy
  - [x] Registros (con la hoja de corrección)
  - [x] Avisos
  - [x] Perfil · PIN del kiosco · Bloqueo
  - [x] Kiosco · Actualizar
- [ ] Aplicar las decisiones de P11 (radios, modo oscuro, colores de estado, altura de botón). Inter + Inter Tight ✅ 2026-12-06.

## Pendientes (bloqueados)
| Qué | Espera |
|---|---|
| Cola de marcajes sin conexión | P7 (decisión) + backend C2 (`id_cliente`) y C3 (`hora_dispositivo`) |
| Push | P10 (Firebase / APNs) + backend C4 (registro del token) y C5 (envío) |
| Liga a la tienda en «Actualiza la app» de iOS | P4 (id de App Store) |
| `GET /app-config` real | Backend C6 |
| Entrar desde Mi AvantCode (`POST /auth/sso` con `pase`), venía de SP-02 | Universal Links / App Links: P4 + B1 |

## Pruebas con el backend real
`node scripts/pruebas-locales/nuevo-kiosco.js` da un código de activación nuevo.

| Prueba | Android | iOS |
|---|---|---|
| Activar con código real (escrito en minúsculas y con guion) | ✅ | ✅ (prueba de interfaz) |
| Hora del servidor y QR que cambia | ✅ | ✅ |
| La llave sobrevive a cerrar y abrir la app | ✅ | — |
| 105 + PIN → «Hola, Administrador.» → registrar entrada | ✅ «Entrada registrada a las 15:22, Administrador.» | ✅ |
| Vuelve al inicio 5 s después de marcar | ✅ | ✅ |
| Salir manteniendo presionada la marca → Entrar | ✅ | ✅ |
| `/app-config` no existe (404) → la app sigue normal | ✅ | ✅ |

## Hallazgos
- **Campo del código:** perdía letras porque el ViewModel reescribía el texto (mayúsculas y guion) mientras el teclado componía. Ahora el campo conserva lo escrito y solo se normaliza para validar y enviar.
- **iOS, salir del kiosco:** dentro del `ScrollView` el `onLongPressGesture` no se disparaba; se usa `simultaneousGesture(LongPressGesture)`. Lo detectó la prueba de interfaz.
- **Teléfono vertical:** el teclado numérico quedaba bajo el pliegue detrás del QR. En pantallas angostas va primero el teclado y al final el QR.
- **`/tokens-web`:**
  - Los 13 colores `--ac-*` coinciden con `Tokens.kt`.
  - La web sí tiene colores de estado, en `control.css`, distintos a los de la app (P11).
  - Academy `sitio.css` usa radios `lg`/`xl` de 28/40 en vez de 24/32.
  - Las alturas de botón van de 48 a 64 sin token (P11).
  - El botón «Corregir» de Registros en iOS medía 36×36 (menos del mínimo de 44): se corrigió.

- **`/auditar-pantalla` (todas las pantallas):**
  - Componentes comunes nuevos: `Titulo` (encabezado) y `BotonReintentar` en Android; `BotonReintentar`, `usa24Horas` y `AvisoTono` que se vuelve a anunciar en iOS; token `OpacidadesAC.deshabilitado`.
  - Horas en el formato del sistema (`formatoHora`). Con 12 h la fila de marcaje no cabía con el lápiz: el estado va debajo del tipo y el lugar.
  - Jalar para recargar en Android lo pone `InicioPantalla` (el scroll es suyo); un `PullToRefreshBox` dentro de un `verticalScroll` no recibe el gesto.
  - La cortina de privacidad de iOS en `.inactive` tapaba los avisos del sistema y hacía las pruebas de interfaz 3-4 veces más lentas: solo se muestra en `.background`.
  - `FLAG_SECURE` solo en compilaciones no depurables: en la variante local las capturas de verificación saldrían en negro.

- **Marca, íconos y tipografía:**
  - La web escribe la marca junta («ΛVΛNTCODE»): prefijo en peso 600 y producto en 300, Inter Tight con 0.08 em. Constantes en `core:designsystem/Marca.kt` (`MarcaAC`).
  - Inter (texto) e Inter Tight (títulos) van empaquetadas (OFL, licencias en `docs/licencias/`): `res/font/` en Android y `Fuentes/` + `UIAppFonts` en iOS.
  - Sobre el panel oscuro la hora y la batería salían oscuras. Android cambia los íconos de la barra de estado solo mientras se ve el panel; iOS pide esquema oscuro en esa pantalla, con el texto de los campos y el teclado fijos en claro.
  - En iOS el fondo del panel dentro del `ScrollView` no llegaba bajo la barra de estado: el fondo de la pantalla pinta esa franja con el tono de arriba del panel (degradado vertical para que no se note la unión).

## Registro
- 2026-12-06 · Se crea el subplan. Se empieza por el kiosco y app-config, que no dependen de nadie.
- 2026-12-06 · Kiosco nativo y app-config en compartido + Android + iOS, probados contra el backend local.
- 2026-12-06 · `/auditar-pantalla` en Hoy, Registros, Avisos, Perfil/PIN/Bloqueo y Kiosco/Actualizar (5 subagentes Sonnet en paralelo, una sola ronda de compilación al final). 107 pruebas compartidas, builds limpios y 3/3 pruebas de interfaz contra el backend real.
- 2026-12-06 · Íconos de Control (B) y Academy (A), marca ΛVΛNT en las dos apps, Inter + Inter Tight y panel oscuro con frase en el inicio de sesión. Verificado en el emulador y el simulador.
- 2026-12-06 · Aviso de «contraseña cambiada/creada» en Perfil y título/subtítulo del formulario como `MiCuenta.jsx`. 111 pruebas compartidas; probado con `control-falso.js` en el emulador y con `FlujoSeguridadUITests` en iOS.
