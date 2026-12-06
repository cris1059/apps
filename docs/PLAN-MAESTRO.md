# Plan Maestro · AvantCode Academy y Control nativas

**Stack:** Kotlin Multiplatform (núcleo) · SwiftUI (iOS) · Jetpack Compose (Android)
**Creado:** 2026-12-04 · **Repo:** `~/Projects/Avantcode/Apps/mobile/avantcode-native`

Este documento es la **visión**: hallazgos de partida, UX de cada app y roadmap. Cambia solo si cambia el plan.
Se ejecuta por **subplanes** (`docs/subplanes/SP-XX-*.md`). Estado y pendientes: [`ESTADO.md`](ESTADO.md). Historial: [`BITACORA.md`](BITACORA.md).

> El repo `../control-academy` (Capacitor) queda **archivado**: solo sirvió de referencia de endpoints,
> permisos y bundle IDs. Ninguna pieza técnica se reutiliza.

---

## 0. Hallazgos en el código actual (base del plan)

### Control (`web/avantcode-control`, API `control.avantcode.mx/api`)
- **QR del kiosco rota cada 30 s** y el servidor acepta ~60–90 s (`backend/utils/kiosco.js`). Marcar con QR sin señal es imposible.
- **Marcajes con hora del servidor, inmutables.** `POST /jornada/marcar` ya acepta `hora_dispositivo`, pero no hay idempotencia ni flujo de envío diferido → offline requiere cambio de backend.
- **Sesión con 3 tipos de token:** `sesion` (12 h), `cambio` (contraseña temporal, 30 min), `desafio` (2FA, 5 min). Sin refresh token.
- **Reglas previas a marcar:** aviso de ubicación aceptado (`AVISO_UBICACION`), `metodo_marcaje` (`SOLO_KIOSCO` / `SOLO_APP`), orden entrada→descanso→salida (`ORDEN`), `JORNADA_TERMINADA`, `QR`.
- **Kiosco:** se autentica con `Authorization: Kiosco <llave>`; se activa con código de 8 caracteres (`POST /kiosco/activar`); las personas marcan con número + PIN.
- **Sin push:** existen avisos y preferencias (`/avisos`) pero no registro de tokens de dispositivo.
- Producto aún cerrado (`ABIERTO` ≠ 1): la revisión de tiendas necesitará cuenta demo.

### Academy (`web/avantcode-academy`, API `api-academy.avantcode.mx/api`)
- **Pagos por transferencia dentro del flujo → riesgo de rechazo** (Apple 3.1.1 / Google Play Billing).
- **Registro abierto → Apple exige borrar la cuenta desde la app** (5.1.1(v)). No existe endpoint.
- **Prácticas `codigo`** (JS / Python-Pyodide / web) corren en navegador: la parte más difícil de llevar a nativo.
- **Videos protegidos** con enlace firmado (3 h); también hay `video_url` externos (no descargables).
- **Verificación y restablecer** llegan por enlace (`/verificar/:token`, `/restablecer/:token`) → Universal Links / App Links.
- JWT de 7 días, sin refresh.

### Se conserva
- Bundle IDs: `mx.avantcode.control`, `mx.avantcode.academy`.
- Textos de permisos (cámara, ubicación *When In Use*). **Sin ubicación en segundo plano.**

---

## 1–2. Estructura y arquitectura

Viven en [`ARQUITECTURA.md`](ARQUITECTURA.md): estructura del monorepo, capas, librerías, capacidades nativas y decisiones técnicas vigentes.

---

## 3. Adaptación de UX web → móvil

### Control (vista de empleado)
- **Tabs:** Hoy · Registros · Avisos · Perfil. El panel del dueño sigue en web en v1 («Abrir panel»).
- **Hoy:** botón grande con la siguiente acción (`siguientes` del servidor), estado de ubicación + precisión, hora; háptica y animación al marcar.
- **QR:** cámara en sheet, lee y marca en un paso.
- **Permisos en contexto:** pantalla propia del aviso de ubicación (`POST /jornada/aviso-ubicacion`) → luego el diálogo del sistema; si niega, pantalla de recuperación con botón a Ajustes.
- **Offline (backend):** marcaje en SQLDelight con `id_cliente` (UUID) + `hora_dispositivo` + ubicación; reenvío con BGTaskScheduler / WorkManager. Backend: idempotencia por `id_cliente` y estado `revision` con `origen: 'sin_conexion'`. QR offline no es posible.
- **Modo kiosco (tableta):** modo de la misma app. Activación con código de 8 caracteres → llave en Keychain; muestra QR rotativo + teclado número/PIN. Guided Access (iPad) / Lock Task (Android).
- **Push:** marcaje registrado, corrección resuelta, horas extra, avisos. Backend: `POST /api/dispositivos-push` y envío FCM/APNs al generar avisos.
- **Sesión:** biometría para re-entrar; agregar `POST /auth/renovar` (refresh).

### Academy
- **Tabs:** Explorar · Mis cursos · Certificados · Perfil.
- **Reproductor:** continuar donde quedaste (`POST /aprender/:slug/ultima`), PiP, velocidad, pantalla completa.
- **Offline de video (v2):** descarga cifrada solo de videos protegidos, con caducidad; requiere endpoint de enlace largo / política de descarga. HLS → `AVAssetDownloadURLSession` en iOS.
- **Progreso offline:** cola local. Exámenes requieren conexión (califica el servidor).
- **Prácticas:** tipos opción múltiple, completar, arrastrar, ordenar, relacionar, memorama, clasificar → **nativos**. Tipo `codigo` → WebView aislado solo para ese reto (o «hazlo en la web» en v1).
- **Certificados:** vista nativa, compartir PDF/enlace; Wallet después.
- **Pagos (DECISIÓN PENDIENTE):** (a) *reader app*: solo gratis y ya adquiridos, sin mencionar compra — **recomendado para v1**; (b) StoreKit 2 + Play Billing con validación de recibos.
- **Obligatorio:** borrar cuenta (`DELETE /auth/cuenta`), Universal Links / App Links (`apple-app-site-association`, `assetlinks.json`).

---

## 4. Flujo de trabajo

Las reglas de trabajo (Definition of Done, contrato primero, ambientes, verificación con MCP y skills) viven en [`../CLAUDE.md`](../CLAUDE.md). Cómo correr todo: [`../README.md`](../README.md).

---

## 5. Roadmap (sprints de 2 semanas) — Control primero

**Por qué Control primero:** valor nativo evidente (cámara, GPS, push, kiosco) que evita el rechazo 4.2; superficie de empleado pequeña; sin conflicto de pagos; usuarios B2B cerrados para la beta.

| Sprint | Subplan | Entregable |
|---|---|---|
| 0 | [SP-00](subplanes/SP-00-entorno.md) | Entorno: JDK, Android SDK, Android Studio, Xcode, `kdoctor` en verde; cuentas Apple Developer / Play Console; decisión de pagos. |
| 1 | [SP-01](subplanes/SP-01-esqueleto.md) | Monorepo (build-logic, catálogo), `core:network`, `core:auth`, `core:storage`; apps «hola» llamando `GET /api/salud` en Android e iOS; CI. |
| 2 | [SP-02](subplanes/SP-02-control-auth.md) | Control: entrar, 2FA, primer acceso, cambio de contraseña, `/auth/yo`, biometría. |
| 3 | [SP-03](subplanes/SP-03-control-hoy.md) | Control: Hoy, aviso de ubicación, marcar GPS, marcar QR, manejo de todos los `codigo`. |
| 4 | [SP-04](subplanes/SP-04-control-registros-avisos.md) | Control: registros, correcciones, avisos/preferencias, perfil. Backend: `id_cliente`, offline, push, refresh. |
| 5 | [SP-05](subplanes/SP-05-control-kiosco-config.md) | Control: cola offline, push, modo kiosco, `app-config`, versión mínima, íconos, accesibilidad. |
| 6 | SP-06 | Beta TestFlight / Play Internal con empresa piloto; fichas, privacidad, cuenta demo → **publicación Control**. |
| 7 | SP-07 | Academy: registro, verificación (Universal Links), entrar, olvidé contraseña, borrar cuenta. |
| 8 | SP-08 | Academy: catálogo, detalle, inscripción gratis, Mis cursos. |
| 9 | SP-09 | Academy: reproductor, lectura, progreso, continuar, certificados. |
| 10 | SP-10 | Academy: exámenes y prácticas nativas (sin `codigo`). |
| 11 | SP-11 | Academy: práctica `codigo` en WebView, push, progreso offline; beta. |
| 12 | SP-12 | **Publicación Academy**. v2: descargas de video e IAP si se decide. |

**Cambios de backend acumulados:** ver [`../backend-changes/`](../backend-changes/).
