# SP-05 · Control · Kiosco nativo, app-config, offline y push

**Objetivo:** cerrar lo que le falta a Control para la beta.
- **Modo kiosco nativo:** una tableta de la sucursal hace lo mismo que `control.avantcode.mx/kiosco`.
  - Se activa con el código de «Kioscos y dispositivos».
  - Muestra la hora y el QR temporal que cambia cada 30 s.
  - Cada persona marca con su número de empleado y su PIN.
- **`app-config` / versión mínima:** la app puede pedir que se actualice cuando el servidor lo indique.
  - Tolera que el endpoint todavía no exista (C6): si responde 404 o falla, no bloquea nada.
- **Cola offline:** ✅ 2026-12-11 (P7: «en revisión»; backend C2–C3 y C8 en rama local).
- **Push:** registro del token listo (C4); el token real y el envío esperan Firebase / APNs (P10) y C5.
- **Diseño, íconos y accesibilidad:** revisión final de cada pantalla antes de SP-06.

**Criterio de terminado:** el kiosco y la versión mínima están probados en Android e iOS contra el backend local (empresa ficticia, ver el README). Offline y push quedan en su propio bloque cuando se destraben.
**Estado:** 🟡 Kiosco, app-config, auditoría, marca, P11, sesión larga, cola sin conexión y rechazados ✅ en compartido + Android + iOS. Falta el push real (P10 + C5) y subir el backend.

## Lo que dice el backend
Fuentes: `routes/kiosco.js`, `utils/kiosco.js`. Web: `paginas/Kiosco.jsx`.

| Endpoint | Respuesta | Notas |
|---|---|---|
| `POST /kiosco/activar` `{codigo}` | `{llave, kiosco{nombre, sucursal, empresa}}` | Código de 8 caracteres, un solo uso, vence en 24 h (`CODIGO`). La llave solo se entrega una vez |
| `GET /kiosco/estado` (`Authorization: Kiosco <llave>`) | `{kiosco, sucursal{nombre, zona}, empresa, ahora, qr, qr_cada_ms}` | Si el kiosco se desactivó: 401 `KIOSCO_INACTIVO` → volver a pedir código |
| `POST /kiosco/identificar` `{numero, pin}` | `{persona{nombre}, siguientes[]}` | `PIN`, `PIN_BLOQUEADO` (5 intentos → 15 min), `SIN_PIN`, `SOLO_APP`, `SIN_REGISTRO` |
| `POST /kiosco/marcar` `{numero, pin, tipo}` | 201 `{mensaje}` | `ORDEN`, `JORNADA_TERMINADA`. Ubicación fija de la sucursal |
| `GET /app-config` (C6) | `{version_minima{ios, android}, flags, mensaje?}` | Público, `max-age=300`. Por omisión "0.0.0" y `{}`. Si falla o da 404, la app sigue |

Límite: 40 peticiones por minuto por IP en `/kiosco`.

**Sesión larga, cola y push** (rama local `app-nativa/control`; contrato completo en `backend-changes/control.md`, «Contrato final programado»). Fuentes: `routes/auth.js`, `routes/cuenta.js`, `routes/jornada.js`, `routes/dispositivosPush.js`, `routes/appConfig.js`, `middleware/auth.js`, `utils/app.js`.

| Endpoint | Respuesta | Notas |
|---|---|---|
| `POST /auth/entrar`, `/auth/dos-pasos`, `/cuenta/primer-acceso`, `/cuenta/contrasena` | + `refresh_token`, `refresh_vence` | Solo si la app se reconoce (agente `AvantCodeControl/…` o `cliente: "app"`) y la sesión es completa (la contraseña temporal no lo trae) |
| `POST /auth/renovar {refresh_token}` (sin `Authorization`) | `{token, refresh_token, refresh_vence, usuario, empresa}` | Rotación estricta: reusar uno ya rotado revoca la familia. 401 `SESION_VENCIDA`; 403 con código (suspendida…). 60 cada 15 min por IP |
| `POST /auth/salir {refresh_token, token_push?}` | `{ok:true}` siempre | Revoca la familia y borra el token push |
| Cualquier ruta con sesión | 401 `SESION_VENCIDA` | Mismo código para el JWT vencido, la versión de sesión cambiada o la baja (`middleware/auth.js`). Sin token: `SIN_SESION` |
| `POST /jornada/marcar` + `id_cliente`, `origen`, `hora_dispositivo`, `ubicacion_simulada`, `equipo:"app"` | 201 (repetido: mismo cuerpo + `Idempotent-Replayed`) | Sin conexión: `HORA_INVALIDA`, `SIN_CONEXION_VENCIDO` (72 h), `QR`, 409 `MARCAJE_POSTERIOR`; `ORDEN` y `JORNADA_TERMINADA` a la hora del marcaje. Queda `estado: 'revision'` |
| `marcaje` (en `/marcar`, `/hoy`, `/mis-registros`) | + `origen`, `recibido`, `ubicacion_simulada`, `id_cliente` | `resumen.enRevision` en las jornadas |
| `POST /dispositivos-push {token, plataforma, app}` · `DELETE {token}` | 201/200 · 200 | Token de 20 a 255 caracteres `[\w:.-]` |

## Decisiones
- **La llave del kiosco** va en `AlmacenSeguro` (Keystore / Keychain) con la clave `control.kiosco`, nunca en Preferencias. Usa su propio cliente HTTP con el esquema `Kiosco`.
- **Entrar al modo kiosco:** desde la pantalla de Entrar, con el enlace «Usar este equipo como kiosco». Solo se puede sin sesión abierta, así que la tableta no guarda la sesión de nadie.
- **Salir del modo kiosco:**
  - Se mantiene presionada la marca y luego se confirma.
  - Al salir se borra la llave; para volver a activarlo hace falta un código nuevo.
  - Para que el personal no pueda salir de la app, se recomienda la fijación de pantalla del sistema: *Fijar app* en Android y *Acceso guiado* en iOS.
- **Inactividad:** igual que la web. A los 30 s sin actividad vuelve al inicio, y 5 s después de marcar. El PIN no queda en memoria.
- **Hora:** la del servidor (se calcula el desfase con `ahora`), en la zona de la sucursal.
- **Sesión larga (C1):**
  - `RenovacionSesion` es el `ProveedorToken` y el `RenovadorSesion` del cliente HTTP (`core:network`): renueva si al token le quedan menos de 2 min (lee el `exp` del JWT) y, tras un 401, renueva y reintenta **una** vez.
  - Un `Mutex` deja una sola renovación a la vez; si otra petición ya renovó, se usa ese token sin volver a llamar.
  - `/auth/renovar` y `/auth/salir` van por un cliente `named("libre")` sin token ni renovación (renovar nunca se llama a sí mismo).
  - El token de renovación va en `AlmacenSeguro` (`control.renovacion`), nunca en Preferencias.
  - 401 al renovar → se borra todo y vuelve a Entrar con el aviso del servidor. 403 → lo mismo que al abrir la app con ese código (cierra con su aviso). Sin red o 5xx → no se cierra nada; `manejarVencida` no cierra si aún hay token de renovación.
  - Abrir la app días después: `restaurar()` renueva y entra a `Activa`, así que pide Face ID / huella si está activo, no la contraseña.
  - «Cerrar sesión» borra lo local al momento y en segundo plano manda `/auth/salir {refresh_token, token_push}`; sin token de renovación, `DELETE /dispositivos-push` con la sesión que había.
  - Además del agente, los cuerpos de entrar, dos pasos y contraseña llevan `cliente: "app"`, por si un motor HTTP cambiara el `User-Agent`.
- **Cola sin conexión (C2/C3, P7):**
  - Todo marcaje lleva `id_cliente` (UUID) y `equipo: "app"`. Si falla por red (no por el servidor), se guarda en `ColaMarcajes` con su `hora_dispositivo`, en `AlmacenSeguro` (`control.cola_marcajes`), porque lleva la ubicación.
  - Se envía en orden, uno por uno, con `origen: 'sin_conexion'` y el mismo `id_cliente`: al cargar Hoy (abrir la app, volver a primer plano, cada minuto), antes de un marcaje nuevo y cuando `MonitorRed` dice que volvió la red.
  - Rechazo definitivo (cualquier 4xx salvo 401, 408, 429 y los 403 `EMPRESA_SUSPENDIDA`, `PRUEBA_TERMINADA`, `DEBE_CAMBIAR_CONTRASENA`) → sale de la cola y Hoy pide una corrección con texto propio por código. Lo demás se queda y se reintenta.
  - Con cola, los botones de Hoy siguen al último pendiente (tras una salida pendiente, nada más por hoy) y el marcaje nuevo va a la cola detrás.
  - Los pendientes se ven en Hoy como «Pendiente de enviar»; los aceptados, «En revisión» en Hoy y Registros (más «sin conexión» junto al lugar).
  - El QR del kiosco no se encola (caduca): se avisa.
  - Cada pendiente lleva el `id` de la persona: nunca se envía con la sesión de otra; los ajenos se descartan a las 72 h.
  - `hora_dispositivo` es la hora cruda del teléfono (no se corrige con el desfase del servidor).
- **Push (C4):** `ProveedorTokenPush` por plataforma; hoy las dos usan `SinPush` (P10). `RaizViewModel` registra el token al activarse la sesión, una vez por persona y token.
- **GPS falso (B3):** Android `Location.isMock` (API 31+) o `isFromMockProvider`; iOS `CLLocation.sourceInformation?.isSimulatedBySoftware` (iOS 15+, el mínimo es 17). Se manda `ubicacion_simulada: true` solo cuando lo detecta.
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
- [x] Aplicar las decisiones de P11 (2026-12-11): colores de estado de `control.css`, radios 12/20/24/32, `AlturasAC` (botón 52 / grande 64) y solo tema claro. Compila en las dos plataformas; falta revisarlo visualmente en el emulador y el simulador. Inter + Inter Tight ✅ 2026-12-06.

### Sesión larga, cola sin conexión y push (backend C1–C4, B2, B3, C6)
- [x] Compartido: `RenovacionSesion` + `RenovadorSesion` en `core:network` (reintento único, `Mutex`), refresh en `AlmacenSeguro`, `/auth/salir`.
- [x] Compartido: `ColaMarcajes`, `id_cliente`, `equipo: "app"`, `origen`, `ubicacion_simulada`; «En revisión» y «Pendiente de enviar»; textos en `TextosCola.kt`.
- [x] Compartido: `PushApi` + `RegistroPush` + `ProveedorTokenPush` (`SinPush`), `MonitorRed` (Android `ConnectivityManager`, iOS `NWPathMonitor`).
- [x] `AppConfigApi` contra la forma real de `/app-config`.
- [x] Pruebas: `RenovacionSesionTest` (13), `ColaMarcajesTest` (9), `RegistroPushTest` (5), más casos en `AppConfigTest` y `MejorLecturaTest`.
- [x] Android: GPS falso, permiso `ACCESS_NETWORK_STATE`, nota de pendientes en Hoy.
- [x] iOS: GPS falso, nota de pendientes en Hoy.
- [ ] Token push real (FCM / APNs): P10.

### Salida con marcajes sin enviar y rechazados (C8) · 2026-12-12
- [x] Compartido: `PerfilViewModel.pedirCerrarSesion` (envía la cola si hay red; si se vacía sale sin preguntar), `confirmacionSalida`, `confirmarSalida`, `cancelarSalida`; textos en `TextosCola.kt` (plural correcto).
- [x] Compartido: `Marcaje.idUsuario` y `Marcaje.revision`, `Hoy.rechazados` (+ `rechazadosDeHoy`), `MisRegistros.rechazados`, estado `rechazado` («Rechazado», tono error), textos en `TextosRegistros.kt`. Todo opcional: sin los campos nuevos nada se rompe.
- [x] Pruebas nuevas: `SalidaConPendientesTest` (8), `MarcajesRechazadosTest` (6). Total `testAndroidHostTest`: 143.
- [x] Android: `AlertDialog` en Perfil; `ListaRechazados` en Hoy y Registros («Pedir corrección» abre la hoja de Registros; desde Hoy cambia a esa pestaña).
- [x] iOS: `alert` con rol destructivo en Perfil; `ListaRechazados` en Hoy y Registros (`RegistrosView` ahora la crea `InicioView`).
- [x] Verificar en emulador y simulador (2026-12-12): rechazados de `empleado1@ejemplo.mx`, confirmación de salida con pendientes, envío al volver la red y «En revisión» (Android); rechazados, colores y radios con `FlujoEmpresaDemoUITests.testMarcajesRechazados` (iOS).

## Pendientes (bloqueados)
| Qué | Espera |
|---|---|
| Push: token real y envío | P10 (Firebase / APNs) + backend C5 (envío). El registro (C4) ya está |
| Liga a la tienda en «Actualiza la app» de iOS | P4 (id de App Store) |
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

- **Sesión larga y cola sin conexión (2026-12-11):**
  - En el emulador, `svc wifi disable` no corta el backend: `adb reverse` va por el cable de adb. Para simular «sin red» contra el backend local hay que quitar el reverse (`adb reverse --remove tcp:5200`) y además apagar el wifi, para que `MonitorRed` vea la caída y la vuelta.
  - Para forzar la renovación sin tocar el backend: adelantar el reloj del emulador 12 h (`settings put global auto_time 0` + `cmd alarm set-time`). El token de sesión «vence» y la siguiente petición renueva antes de salir. Regresar el reloj al terminar (`auto_time 1`).
  - Kotlin 2 ya hace smart cast de `push` dentro de `cerrarSesion` (el `?.` daba advertencia).
  - No hay sesión SSO en la app todavía (B1/P4): `RespuestaEntrar` ya trae los campos de renovación para cuando exista.

### 2026-12-12 · Salida con pendientes y rechazados
- «Cerrar sesión» ya no llama directo a `cerrarSesion()`: pasa por `pedirCerrarSesion()`. Sin red no intenta enviar (usa `MonitorRed`); con red intenta una vez y pregunta con lo que quede.
- `/jornada/hoy` trae `rechazados` desde el inicio del día más antiguo de la jornada (puede incluir ayer): Hoy solo muestra los de `fecha` de hoy. En `/mis-registros` van fuera de `jornadas` y no cuentan en el resumen.
- Un `validado` con `revision.resultado = validado` que venía de sin conexión se ve como un registro normal («En su zona», más «sin conexión» en el lugar).
- Corregir un rechazado manda `id_marcaje_original` del rechazado; el backend lo deja en `rechazado` al aprobar la corrección (`jornada.js`, resolver).
- El emulador Pixel_API_37 se reinició varias veces (system server caído, «Process system isn't responding») durante la verificación; no se pudo completar la prueba en pantalla.
- **Verificación del 2026-12-12:**
  - La Mac tiene 8 GB: emulador (API 37 sube la RAM a 4 GB) + simulador + Docker + daemons de Gradle la dejan sin memoria y el emulador se cae. Se revisa **una plataforma a la vez** (`./gradlew --stop`, apagar el simulador). Si el emulador no arranca por «multiple emulators», borrar `~/.android/avd/Pixel_API_37.avd/*.lock`.
  - Sin red, Hoy mostraba a la vez el error rojo de la recarga y el aviso ámbar «quedó guardado». Al encolar se quita el error de recarga (`ColaMarcajesTest.alGuardarEnLaColaSeQuitaElErrorDeRecarga`).
  - Con los datos de prueba, la jornada del 6 dic de empleado1 suma 127 h: seguía abierta y, al rechazar la entrada del 11 dic, los marcajes de ese día se pegaron a ella. Es regla del backend (rechazar no reacomoda); queda como pendiente de decisión.

## Registro
- 2026-12-06 · Se crea el subplan. Se empieza por el kiosco y app-config, que no dependen de nadie.
- 2026-12-06 · Kiosco nativo y app-config en compartido + Android + iOS, probados contra el backend local.
- 2026-12-06 · `/auditar-pantalla` en Hoy, Registros, Avisos, Perfil/PIN/Bloqueo y Kiosco/Actualizar (5 subagentes Sonnet en paralelo, una sola ronda de compilación al final). 107 pruebas compartidas, builds limpios y 3/3 pruebas de interfaz contra el backend real.
- 2026-12-06 · Íconos de Control (B) y Academy (A), marca ΛVΛNT en las dos apps, Inter + Inter Tight y panel oscuro con frase en el inicio de sesión. Verificado en el emulador y el simulador.
- 2026-12-06 · Aviso de «contraseña cambiada/creada» en Perfil y título/subtítulo del formulario como `MiCuenta.jsx`. 111 pruebas compartidas; probado con `control-falso.js` en el emulador y con `FlujoSeguridadUITests` en iOS.
- 2026-12-11 · Decisiones P7 y P11. Backend C1–C4, C6, B2, B3 y T1 en la rama local `app-nativa/control` del repo web. App: sesión larga, cola sin conexión, GPS falso, registro de push (sin token real) y diseño P11 (colores de estado, radios, `AlturasAC`, solo claro).
- 2026-12-12 · Backend C8 (validar/rechazar) y C9 (avisos). App: confirmación al cerrar sesión con pendientes y marcajes rechazados. 155 pruebas; verificado en el emulador y el simulador contra el backend real.
