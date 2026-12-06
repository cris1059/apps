# SP-03 · Control · Hoy y marcaje (GPS / QR)

**Objetivo:** la pestaña Hoy de Control, igual que «Mi jornada» de la web:
- Reloj del servidor, estado del día, lugar, turno y tiempo trabajado.
- Aviso de ubicación (se acepta una vez).
- Marcar entrada, descanso y salida con GPS, o con el QR del kiosco.
- Todos los `codigo` de error del backend.

**Criterio de terminado:** flujos probados en Android e iOS contra el backend real o contra `scripts/control-falso.js`.
**Estado:** ✅ Compartido + Android + iOS · 3 pendientes de backend (B1–B3)

## Lo que dice el backend
Fuentes: `web/avantcode-control/backend/routes/jornada.js`, `utils/jornada.js`, `utils/kiosco.js`. Web: `frontend/src/paginas/jornada/MiJornada.jsx`, `componentes/EscanerQR.jsx`.

| Endpoint | Respuesta | Notas |
|---|---|---|
| `GET /jornada/hoy` | `ahora, fecha, zona, registra_jornada, metodo_marcaje (app/kiosco/ambos), hay_kiosco, acepto_ubicacion, terminada, modalidad, lugar, turno, siguientes, marcajes, hoy, resumen` | `resumen` viene en camelCase (`minutosTrabajados`, `enDescanso`, `abierta`) |
| `POST /jornada/marcar` `{tipo, latitud, longitud, precision, hora_dispositivo, qr?, equipo}` | 201 `{marcaje, ubicacion{estado, distancia, zona}, mensaje, siguientes}` | Ver los códigos abajo |
| `POST /jornada/aviso-ubicacion` | `{ok}` | Versión del aviso: `2026.1` |

Códigos de error de `marcar`:

| Estado | Códigos |
|---|---|
| 400 | `DATOS_INVALIDOS`, `QR` (vencido o ajeno) |
| 403 | `SIN_REGISTRO`, `AVISO_UBICACION`, `SOLO_KIOSCO`, `SOLO_APP` |
| 409 | `ORDEN` y `JORNADA_TERMINADA` (traen `siguientes`) |

- **Orden de los marcajes:**
  - Sin marcajes: solo `entrada`.
  - Después de `entrada` o de `fin_descanso`: `inicio_descanso` o `salida`.
  - Después de `inicio_descanso`: solo `fin_descanso`.
- **Una jornada por día.** Si ya marcó la salida, la siguiente entrada es al día siguiente.
- **QR del kiosco:**
  - La clave es `id.ventana.firma`, cambia cada 30 s y vale unos 60–90 s.
  - El kiosco muestra `https://control.avantcode.mx/panel/marcar?k=<clave>`.
- **Ubicación:**
  - Si `precision` pasa de 1000 m, o el `equipo` es «computadora», se guarda como aproximada y no revisa la geocerca.
  - Con QR, siempre queda `validado`.

## Checklist

### Compartido (`apps/control/shared/.../jornada`, `ui/HoyViewModel.kt`) ✅
- [x] **Modelos:** `Hoy`, `Marcaje`, `Resumen`, `Lugar`, `Turno`, `RespuestaMarcar`, más los enums `TipoMarcaje` y `MetodoMarcaje`.
- [x] **`JornadaApi`:** hoy, marcar y aviso-ubicacion.
- [x] **`ProveedorUbicacion`:** interfaz que implementa cada plataforma. Usa la misma lógica de «mejor lectura» que la web (`mejorLectura`):
  - Termina en cuanto una lectura llega a 30 m o menos.
  - Si no, 4 s después de la primera lectura, con un máximo de 12 s.
  - Con QR es rápida: 0.3 s y máximo 8 s.
- [x] **`claveDelQR`:** copia exacta de la web. Acepta el enlace del kiosco o la clave sola.
- [x] **`BuzonEnlaces`:** guarda el QR del kiosco que abrió la app (enlace) hasta que la pestaña Hoy esté lista.
- [x] **`HoyViewModel`:** carga y recarga, aceptar aviso, marcar con GPS o QR, leer QR, usar el enlace. Además:
  - Botones según `siguientes` y `metodo_marcaje`. En «solo kiosco», salen hasta leer el QR.
  - Reloj con el desfase del servidor y tiempo trabajado al segundo.
  - Los errores `ORDEN`, `JORNADA_TERMINADA`, `AVISO_UBICACION`, `SIN_REGISTRO`, `SOLO_KIOSCO` y `SOLO_APP` recargan el día.
  - El error `QR` descarta la clave.
  - 401 de sesión vencida → vuelve al login.
- [x] **Textos compartidos** (`TextosJornada.kt`): los mismos de la web, para que Android e iOS digan lo mismo.
- [x] **Corregido:** `equipo: "celular"` no se enviaba, porque la configuración JSON omite los valores por omisión. Ahora va con `@EncodeDefault` y lo cubre una prueba.
- [x] **26 pruebas nuevas:** clave QR y buzón (5), textos y fechas (5), mejor lectura de GPS (3), `HoyViewModel` con servidor simulado (12) y regresión de biometría (1). **Total del repo: 57.**

### Android ✅
- [x] **GPS con `LocationManager`** del sistema (`UbicacionAndroid`), sin Google Play Services.
  - Funciona también en equipos sin servicios de Google.
  - Con permiso «aproximado» marca igual, y el servidor lo guarda como ubicación aproximada.
- [x] **Permiso de ubicación** solo «mientras se usa la app». Se pide al pulsar marcar.
  - Si se niega: mensaje en español y botón «Abrir ajustes».
- [x] **Lector de QR de Google** (`play-services-code-scanner` 16.1.0):
  - Abre su propia pantalla de cámara. La app no pide permiso de cámara ni guarda imágenes.
  - Se descarga con la app (`barcode_ui` en el manifiesto).
- [x] **Enlace del kiosco** `https://control.avantcode.mx/panel/marcar?k=…`:
  - Si se escanea el QR con la cámara normal, abre la app y la lleva a la pestaña Hoy.
  - Si la jornada tiene una sola opción, marca de inmediato.
- [x] **Pantalla Hoy:**
  - Reloj, estado del día, aviso de ubicación y botones (entrada y salida como principales).
  - QR del kiosco con «Cancelar QR», resultado del marcaje (verde, ámbar si quedó fuera de zona, rojo si hubo error) y datos del día.
  - Lista «Tus registros de hoy».
  - Vibración al marcar, avisos anunciados por TalkBack y recarga cada minuto y al volver a la app.
- [x] **Tema:** el lima ya no se usa como texto. La etiqueta de la pestaña activa no se leía; ahora el lima es solo el indicador. Se quitó el tinte morado de Material.
- [x] **Corregido (de SP-02):**
  - Al cerrar sesión desde la pantalla de bloqueo, la biometría seguía activa y la siguiente entrada se bloqueaba.
  - Si el equipo ya no tiene huella ni PIN, la persona quedaba atorada.
  - Ahora cualquier pérdida de sesión apaga la biometría (`RaizViewModel`) y el bloqueo solo se pide si el equipo puede autenticar.
- [x] **Probado en el emulador (API 37) con el servidor falso:**
  - Aviso, permiso negado y luego concedido.
  - Entrada dentro de la zona (precisión 5 m).
  - Descanso fuera de zona (823 m).
  - Fin de descanso con el enlace del kiosco (una opción: marca solo).
  - QR vencido con dos opciones (pide elegir, luego error y descarta).
  - El lector de Google abre y se puede cancelar.
  - Salida, jornada terminada y modo «solo kiosco».
- [x] **Probado también con el APK de release** (R8, 3.3 MB, sabor local, firmado con la llave de depuración): login, aviso y entrada.

### iOS ✅
- [x] `UbicacionIos` (Core Location) en `iosMain`, compila.
- [x] `ControlViewModels.hoy()` y `ControlViewModels.recibirEnlace(url)` para Swift.
- [x] Pantalla Hoy en SwiftUI (`Jornada/HoyView`, `PermisoUbicacion`).
- [x] Lector QR con `DataScannerViewController` (VisionKit, `Jornada/LectorQR`). El simulador no tiene cámara: probar en equipo real.
- [x] `Info.plist`: ubicación, cámara y Face ID.
- [x] `.onOpenURL` → `recibirEnlace`.
- [ ] Associated Domains `applinks:control.avantcode.mx` → necesita el Team ID de Apple (P4) y el archivo AASA (B1).
- [x] Prueba de interfaz `ControlUITests/FlujoJornadaUITests`: login → aviso → permiso → entrada → perfil (en verde contra `control-falso.js`).

## Pendientes de backend (cambian la web: aprobarlos antes)
| # | Pendiente | Por qué |
|---|---|---|
| B1 | Publicar `/.well-known/assetlinks.json` (Android) y `apple-app-site-association` (iOS) en `control.avantcode.mx` | Sin ellos, escanear el QR del kiosco con la cámara normal abre la web, no la app. Requiere la huella SHA-256 de la llave de firma de Play (SP-06) y el Team ID de Apple (P4). |
| B2 | Guardar `metodo = 'app'` en los marcajes de la app nativa. Hoy se guarda `'web'` (o `'qr'`). | El valor `app` ya existe en el modelo. Sirve para saber desde dónde marcan. Propuesta: aceptar `equipo: "app"`, o detectar el agente `AvantCodeControl/`. |
| B3 | Decidir si se detecta la **ubicación simulada** (apps de GPS falso) | Android lo sabe (`Location.isMock`) y la web no. Si se quiere, la app manda `ubicacion_simulada: true` y el panel lo marca. Es decisión de producto. |

## Cómo probar
```bash
node scripts/control-falso.js            # servidor falso :5200 (jornada en memoria)
./scripts/backend-local.sh               # adb reverse
adb emu geo fix -99.1332 19.4326         # dentro de la geocerca «Matriz» (150 m)
adb emu geo fix -99.1332 19.44           # fuera (~823 m)
./gradlew :apps:control:androidApp:installLocalDebug
# Enlace del kiosco (clave válida en el servidor falso = id 3):
adb shell am start -a android.intent.action.VIEW -d "https://control.avantcode.mx/panel/marcar?k=3.59012345.AbCdEfGh_jKlMn-p" mx.avantcode.control.local
# Modos: solo kiosco / reiniciar el día / volver a pedir el aviso
curl -X POST localhost:5200/api/falso/config -H 'Content-Type: application/json' -d '{"metodo":"kiosco","reiniciar":true,"acepto":false}'
```

## Registro
- **2026-12-06:** compartido y Android completos y probados. Después, iOS al día con XCUITest en verde. Ver [BITACORA](../BITACORA.md).
