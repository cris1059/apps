# Cambios de backend · AvantCode Control

Repo: `web/avantcode-control/backend` · Base: `control.avantcode.mx/api`
Estado: C1–C4, C6, B2, B3 y T1 **aprobados** por el usuario el 2026-12-11 (se programan en una rama local del repo web, sin push). C5 espera Firebase (P10); B1 espera el Team ID (P4) y la huella de Play; C7 se ve en SP-06.
Decisión P7 (2026-12-11): el marcaje sin conexión se acepta y queda «en revisión».
C8 y C9 aprobados el 2026-12-12. También confirmado: en un marcaje sin conexión cuenta la hora del teléfono y la de llegada se guarda en `recibido`.

| # | Cambio | Por qué | Sprint |
|---|---|---|---|
| C1 | `POST /auth/renovar` + refresh token (rotativo, guardado con hash, revocable con `version_sesion`) | El token de sesión dura 12 h; la app no debe pedir contraseña cada día | 4 |
| C2 | `POST /jornada/marcar` acepta `id_cliente` (UUID) y es idempotente: mismo `id_cliente` → misma respuesta, sin duplicar | Reintentos de red y cola offline | 4 |
| C3 | Marcaje diferido: campo `origen: 'en_linea' \| 'sin_conexion'`; si `sin_conexion`, se usa `hora_dispositivo`, se conserva `hora_servidor` de recepción y queda `estado: 'revision'` | Checar sin señal sin romper la regla de inmutabilidad | 4 |
| C4 | `POST /api/dispositivos-push { token, plataforma: 'ios'\|'android', app: 'control' }` y `DELETE` al cerrar sesión | Notificaciones push | 4 |
| C5 | Envío FCM (y APNs vía FCM) cuando se crea un aviso (marcaje, corrección resuelta, horas extra) respetando `/avisos/preferencias` | Push | 5 |
| C6 | `GET /api/app-config` → `{ version_minima: { ios, android }, flags: {}, mensaje? }` | Forzar actualización y banderas remotas | 5 |
| B1 | Publicar `/.well-known/assetlinks.json` y `apple-app-site-association` en `control.avantcode.mx` | Que el QR del kiosco escaneado con la cámara abra la app. Requiere la huella SHA-256 de Play (SP-06) y el Team ID (P4) | 6 |
| B2 | Guardar `metodo = 'app'` en los marcajes de la app nativa (hoy se guarda `'web'` o `'qr'`): aceptar `equipo: "app"` o detectar el agente `AvantCodeControl/` | Saber desde dónde marcan | 5 |
| B3 | (Decisión de producto) Aceptar `ubicacion_simulada: true` y marcarlo en el panel | Detectar apps de GPS falso (Android lo sabe con `Location.isMock`) | 5 |
| T1 | `routes/jornada.js`: «Inicio/Fin de descanso registrada» → «registrado» | Concordancia en web y apps | — |
| C8 | Validar / Rechazar marcajes «en revisión» desde el panel (quien administra). Rechazado = no cuenta en la jornada; queda en la bitácora y se avisa a la persona | El marcaje sin conexión debe poder confirmarse o descartarse | 5 |
| C9 | Avisos al administrador por marcaje «en revisión» y por ubicación simulada (tipos nuevos en `/avisos/preferencias`) | Que quien administra se entere sin buscar | 5 |
| C7 | Cuenta demo para revisión de App Store / Play (empresa de prueba) accesible aunque `ABIERTO` ≠ 1 | Apple/Google necesitan entrar | 6 |

Notas:
- El modo kiosco nativo usa los endpoints existentes (`/kiosco/activar`, `/kiosco/estado`, `/kiosco/identificar`, `/kiosco/marcar`); no requiere cambios.
- CORS no aplica a apps nativas.

## Contrato final programado (2026-12-11)
Rama local `app-nativa/control` de `web/avantcode-control` (sin commit ni push). Probado con curl contra el backend local.

**La app se reconoce** por el agente `AvantCodeControl/…` o `cliente: "app"` en el cuerpo. La web no cambia.

### C1 · Sesión larga
- `POST /api/auth/entrar`, `/auth/dos-pasos`, `/auth/sso`, `/cuenta/primer-acceso` y `/cuenta/contrasena` agregan `refresh_token` (43 caracteres, base64url) y `refresh_vence` (ISO) cuando la sesión es completa. El token de tipo «cambio» (contraseña temporal) no lo trae.
- `POST /api/auth/renovar { refresh_token }` (sin `Authorization`; 60 cada 15 min por IP) → 200 `{ token, refresh_token, refresh_vence, usuario, empresa }`. Rotación estricta: el anterior queda inválido y **reusarlo revoca la familia** → la app hace **una renovación a la vez**.
  - 400 `DATOS_INVALIDOS` (falta el token) · 401 `SESION_VENCIDA` (desconocido, vencido, revocado, otra `version_sesion`, baja o reuso) · 403 con el `codigo` de siempre (empresa suspendida, prueba terminada…; el token sigue sirviendo si se reactiva).
- `POST /api/auth/salir { refresh_token, token_push? }` (nuevo; sin `Authorization`) revoca la familia y borra el token push. Siempre 200 `{ok:true}`.
- Duración: sesión 12 h; renovación 60 días desde cada emisión (`APP_RENOVACION_DIAS`). Se guarda SHA-256 en `sesiones_app`.

### C2 · C3 · B2 · B3 · `POST /api/jornada/marcar`
- Campos opcionales: `id_cliente` (UUID), `origen: 'en_linea' | 'sin_conexion'`, `hora_dispositivo` (ISO, obligatoria con `sin_conexion`), `ubicacion_simulada: boolean`, `equipo: 'app'`.
- Idempotente por (persona, `id_cliente`), revisado antes que cualquier otra validación: el reintento responde 201 con el mismo cuerpo y el encabezado `Idempotent-Replayed: true`.
- Sin conexión: 400 `HORA_INVALIDA` (más de 2 min en el futuro o falta), 400 `SIN_CONEXION_VENCIDO` (más de 72 h, `MARCAJE_SIN_CONEXION_HORAS`), 400 `QR` (el QR caduca), 409 `MARCAJE_POSTERIOR` (ya hay uno posterior → la cola se manda **en orden** y, si choca, se pide corrección). `ORDEN` y `JORNADA_TERMINADA` se validan a la hora del marcaje.
- Queda `estado: 'revision'`; `hora_servidor` = hora del marcaje (la del teléfono) y `recibido_en` = hora de recepción (en la API, `recibido`). Mensaje: «Entrada registrada sin conexión a las HH:MM. Queda en revisión: tu administrador lo verá.»
- `marcaje` en la respuesta, `/hoy`, `/mis-registros` y `/registros` agrega `origen`, `recibido`, `ubicacion_simulada` e `id_cliente`. Panel: filtro `estado=revision`, `en_revision` y `ubicacion_simulada` en `/jornadas` y en el CSV.
- `metodo = 'app'` con `equipo: "app"` o el agente de la app (con QR sigue `qr`).

### C4 · Registro de push
- `POST /api/dispositivos-push { token, plataforma: 'ios'|'android', app?: 'control' }` con sesión → 201 alta · 200 ya existía (si era de otra cuenta, pasa a esta) · 400 `DATOS_INVALIDOS` · 401 `SIN_SESION`.
- `DELETE /api/dispositivos-push { token }` → 200 aunque no exista.
- Las bajas no borran sus tokens: C5 debe filtrar personas activas.

### C6 · `GET /api/app-config`
Público, `Cache-Control: max-age=300` → `{ version_minima: { ios, android }, flags: {}, mensaje? }` desde `APP_VERSION_MINIMA_IOS`, `APP_VERSION_MINIMA_ANDROID`, `APP_FLAGS` (JSON) y `APP_MENSAJE`. Por omisión "0.0.0" y `{}`.

### T1
«Inicio/Fin de descanso registrado» en `routes/jornada.js` y también en `routes/kiosco.js`.

### Esquema
`sequelize.sync()` crea `sesiones_app` y `dispositivos_push`; `utils/migraciones.js` agrega a `marcajes` `recibido_en`, `id_cliente`, `ubicacion_simulada`, el valor `'revision'` en `estado` y el índice único `(id_usuario, id_cliente)`. Se aplica solo al arrancar.

### C8 · Revisar marcajes «en revisión» (programado 2026-12-12)
- `POST /api/jornada/marcajes/:id/revisar { decision: 'validar' | 'rechazar', motivo?: string ≤255 }`, con el permiso de resolver correcciones (dueño, administrador, RH; supervisor solo su sucursal).
  - 200 `{ ok, marcaje }` · 400 `DATOS_INVALIDOS` · 403 `SIN_PERMISO` · 403 `PROPIA` (registro propio, salvo el dueño) · 404 `NO_EXISTE` · 409 `NO_EN_REVISION` (con `estado`).
- Validar → `validado`. Rechazar → `rechazado`: no se borra y no cuenta en jornada, orden, horas, reportes, CSV ni avisos periódicos. Rechazar no reacomoda lo que sigue; la persona pide corrección.
- Columnas nuevas en `marcajes`: `id_reviso`, `revisado_en`, `motivo_revision`. Bitácora `marcaje_validado` / `marcaje_rechazado`.
- Cada marcaje agrega `id_usuario` y `revision: { resultado, en, motivo } | null`. `/hoy` y `/mis-registros` **no** incluyen los rechazados en `marcajes`: van aparte en `rechazados: [marcaje]` (la app debe mostrarlos como «Rechazado»). `/jornadas` agrega `por_revisar`; `/registros` acepta `estado=rechazado`.

### C9 · Avisos (programado 2026-12-12)
Tipos nuevos en `/avisos/preferencias` (por omisión activos): `marcaje_en_revision` y `ubicacion_simulada` para quien administra, y `marcaje_revisado` para la persona.
