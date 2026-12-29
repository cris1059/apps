# Cambios de backend · AvantCode Control

Repo: `web/avantcode-control/backend` · Base: `control.avantcode.mx/api`
Estado: C1–C4, C6, B2, B3 y T1 **aprobados** por el usuario el 2026-12-11 (se programan en una rama local del repo web, sin push). C5 espera Firebase (P10); B1 espera el Team ID (P4) y la huella de Play; C7 se ve en SP-06. C7 (precisado), C10 y C11 están propuestos y **esperan aprobación** (2026-12-14, sección «Propuesta SP-06»). C13 (P16) está propuesto y **espera aprobación** (2026-12-27).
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
| C7 | (Precisado en SP-06, **por aprobar**) Empresa de revisión en producción, estable y que se reinicia sola: sin `prueba_vence`, sin dos pasos, app y kiosco permitidos, datos ficticios. `ABIERTO` no se toca (la API no lo revisa). Detalle abajo | Apple/Google necesitan entrar sin ayuda | 6 |
| C10 | (**Por aprobar**) Código de kiosco reutilizable solo para la empresa de revisión. Detalle abajo | El revisor no puede activar el kiosco: hoy el código es de un uso y vence en 24 h | 6 |
| C11 | (Opcional, **por aprobar**) Texto de `PRUEBA_TERMINADA` sin invitación a contratar cuando la petición viene de la app | Apple 3.1.1. La app ya pone su propio texto: esto es solo respaldo | 6 |
| C13 | (P16, **por aprobar**) Una jornada sin salida no junta marcajes de días distintos ni impide marcar la entrada del día siguiente. Detalle abajo | Horas correctas cuando alguien olvida la salida o se le rechaza la entrada | 6 |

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

## Propuesta SP-06 · C7, C10 y C11 (por aprobar, 2026-12-14)
Nada de esto se programa hasta que el usuario lo apruebe. Se programaría en la rama del backend y se probaría con el backend local. Fuentes revisadas: `utils/prueba.js`, `routes/kiosco.js` (`/activar`), `models/Empresa.js`, `models/Dispositivo.js`, `middleware/auth.js`.

**Cómo se identifica la empresa de revisión:** con la variable de entorno `EMPRESA_REVISION_ID` (id de la empresa). No hay columna nueva ni migración. Sin la variable, nada de lo siguiente se activa, y en local apunta a «Empresa Demo».

### C7 · Empresa de revisión
- Script nuevo en el backend, `scripts/empresa-revision.js`, idempotente. Crea la empresa si no existe y, si ya existe, la **reinicia**:
  - Empresa `activa`, `prueba_vence = null`, plan con geocercas y nombre ficticio (por ejemplo «Cafetería Demo»).
  - Una sucursal con zona (coordenadas ficticias). Marcar fuera de zona se acepta, como hoy.
  - Dos cuentas sin dos pasos, sin contraseña temporal y con `metodo_marcaje` que permite app y kiosco. Una de **empleado** con PIN de kiosco y otra de **administrador** (por si el revisor quiere ver «en revisión» o correcciones; P26).
  - `acepto_ubicacion = false` en las dos, para que el revisor vea el aviso de ubicación antes del primer marcaje.
  - Registros de ejemplo de los últimos días: jornadas completas, un marcaje «en revisión», una corrección pendiente y avisos.
  - Al reiniciar: borra los marcajes, correcciones, avisos, sesiones de app y tokens push de esa empresa, revoca sus kioscos y vuelve a sembrar.
- Las contraseñas y el PIN se leen de variables de entorno del servidor (`REVISION_CONTRASENA`, `REVISION_PIN`) y se copian **solo** a App Store Connect y Play Console. Nunca van en git ni en los docs.
- Se corre a mano la primera vez y después **cada noche** con el cron del servidor (P26). Así un revisor no hereda lo que hizo otro.
- **Candados dentro de la empresa de revisión.** Con las cuentas compartidas, un revisor podría dejar fuera al siguiente. Se bloquean con 403 `CUENTA_REVISION` («Esta es una cuenta de demostración: esta opción está desactivada.»):
  - Cambiar contraseña o correo.
  - Activar dos pasos.
  - Dar de baja personas.
  - Suspender la empresa.

  **Cambiar el PIN sí se permite**, porque es parte de lo que el revisor prueba; el reinicio nocturno lo restaura.
- La app no cambia: muestra el texto del servidor como respaldo (`mensajeDe`).

### C10 · Kiosco de revisión
- Variable de entorno `KIOSCO_REVISION_CODIGO` (8 caracteres, mismo alfabeto que los códigos normales), válida **solo** para `EMPRESA_REVISION_ID`.
- En `POST /kiosco/activar`, si el código normalizado coincide (comparación de tiempo constante), **no se consume**: se crea un `Dispositivo` nuevo, ya `activo`, «Kiosco revisión N», en la primera sucursal de la empresa. La respuesta es igual a la de una activación normal (llave y QR).
- Sigue el límite de intentos actual (40 por minuto). Bitácora `activar_kiosco` con `despues: { revision: true }`.
- El reinicio nocturno de C7 revoca esos dispositivos.
- Sin la variable, `/activar` funciona igual que hoy. Si se descarta C10, se manda un video del kiosco en las notas de revisión.

### C11 · Texto de `PRUEBA_TERMINADA` para la app (opcional)
- Si la petición viene de la app (agente `AvantCodeControl/` o `cliente: "app"`, igual que en C1), el `error` queda así: «La prueba gratis de AvantCode Control terminó. Para seguir usándolo, habla con quien administra tu empresa.» El `codigo` no cambia y la web tampoco.
- Lugares: `middleware/auth.js`, `routes/auth.js`, `routes/kiosco.js` y cualquier otro que responda con `PRUEBA_TERMINADA` (`routes/mi.js` y `routes/sistema.js` son de la web: se revisan, no se tocan).
- Recomendación: hacerlo solo si la revisión de Apple lo pide. La app ya mostrará su propio texto (A4 de SP-06).

## Propuesta SP-06B · C12 (aprobada por el usuario el 2026-12-16)
Se programa junto con el despliegue del backend (PR avantcode-control#1); después, la barra de horas esperadas en Registros. Fuentes revisadas: `routes/jornada.js` (`/mis-registros`, `rango()`, `armarReporte`) y `utils/jornada.js` (`minutosTurno`, `turnoAplicaEn`, `obligatoriosEntre`).

### C12 · Horas esperadas del periodo en `GET /api/jornada/mis-registros`
- **Para qué:** el resumen de Registros en la app mostraría «horas trabajadas contra esperadas» con una barra de progreso (guía de UI revisada con el usuario). La app no puede calcular las esperadas con confianza: dependen del turno asignado en cada fecha (`AsignacionTurno`), de los días en que aplica y de los descansos obligatorios, y la app solo conoce el turno de hoy.
- **Cambio (solo agrega un campo, compatible):** la respuesta suma
  ```json
  "periodo": { "minutos_trabajados": 1083, "minutos_programados": 4320, "dias_programados": 8 }
  ```
  - `minutos_programados`: suma de `minutosTurno(turno)` de cada fecha del rango (sin pasar de hoy) en la que la persona tiene turno vigente y `turnoAplicaEn(turno, día)`, quitando los días de `obligatoriosEntre(desde, hasta)`. Es el mismo criterio que `armarReporte` usa para el reporte del admin.
  - `dias_programados`: cuántas de esas fechas cuentan.
  - `minutos_trabajados`: la suma de `resumen.minutosTrabajados` de las jornadas del rango (la app ya la calcula; se incluye para que la cifra y la barra salgan de la misma fuente).
  - Sin turno asignado en todo el rango: `minutos_programados: null` (la app muestra solo las trabajadas).
- **Sin cambios:** parámetros, `rango()` (hasta 62 días), permisos y la web. Sin columnas nuevas ni migración.
- **App:** si llega `periodo.minutos_programados`, la tarjeta de resumen muestra «18 h 3 min de 72 h» y la barra; si no llega (backend viejo) o es `null`, queda como hoy.

## Propuesta P16 · C13 (por aprobar, 2026-12-27)
Fuentes revisadas: `routes/jornada.js` (`VENTANA_ABIERTA`, `agruparJornadas`, `ultimoMarcaje`, `/hoy`, `/marcar`), `routes/kiosco.js` (`siguientesDe`), `utils/jornada.js` (`SIGUIENTES`, `resumirDia`) y `utils/avisos.js`. Leído en el código; falta reproducirlo con una prueba antes de cambiarlo.

**Lo que ya hace bien:** 20 h después del último marcaje, una jornada sin salida deja de estar abierta, se marca «Sin salida» y no suma más horas.

**Los dos huecos:**
1. **Marcajes pegados a una jornada vieja (las 127 h).** `agruparJornadas` solo abre una jornada con una `entrada`. Si se rechaza la entrada de un día, sus demás marcajes se suman a la última jornada que quedó sin salida, aunque sea de días antes.
2. **No se puede marcar la entrada del día siguiente.** Las 20 h se cuentan desde el **último marcaje**. Ejemplo: fin de descanso a las 15:00 y salida olvidada. A las 9:00 del día siguiente van 18 h, así que solo se ofrece «Inicio de descanso» o «Salida», y `entrada` responde 409 `ORDEN`. Si marca salida, queda una jornada de unas 24 h.

### C13a · Separar por hueco
En `agruparJornadas`, abrir también una jornada nueva si pasaron más de `VENTANA_ABIERTA` (20 h) desde el marcaje anterior. La vieja queda «Sin salida» en su último marcaje; la nueva queda en su propia fecha, sin entrada. Aplica a `/hoy`, `/mis-registros`, `/jornadas` y los reportes, porque todos usan esa función.

No se separa por día de calendario: cortaría los turnos nocturnos a medianoche.

### C13b · Permitir la entrada del día siguiente
Una jornada sin salida deja de estar abierta en lo que ocurra **primero**:
- 20 h después del último marcaje (como hoy), o
- 6 h después del fin programado del turno con el que entró. Sin turno, 16 h después de la entrada.

| Caso | Se cierra | Al día siguiente |
|---|---|---|
| Turno 09:00–18:00, olvida la salida | 00:00 | Puede marcar entrada |
| Turno nocturno 22:00–06:00 | 12:00 | Puede marcar su salida hasta mediodía |
| Sin turno, entró a las 09:00 | 01:00 | Puede marcar entrada |

- El margen de 6 h deja lugar a horas extra. Quien trabaje más allá ya no podría marcar su salida y pediría una corrección. **El usuario decide si 6 h alcanza.** Iría en una variable de entorno, `JORNADA_MARGEN_HORAS`.
- La regla vive en una sola función, que usan `ultimoMarcaje`, `agruparJornadas`, el kiosco y los avisos (hoy `utils/avisos.js` repite las 20 h).
- Un marcaje sin conexión se evalúa a la hora en que se marcó, como hoy.

### Lo que no cambia
- No se inventa una hora de salida: queda «Sin salida» y la persona pide una corrección.
- No se borra ni modifica ningún marcaje. Sin columnas nuevas ni migración: las jornadas se calculan al consultar, así que **los reportes de fechas pasadas también se corrigen** y sus totales pueden cambiar.
- Mismos campos y códigos de error. La app no cambia.

### Pruebas al programarlo
Entrada rechazada con una jornada vieja sin salida; salida olvidada con y sin descanso; turno nocturno; sin turno; horas extra dentro y fuera del margen; kiosco; marcaje sin conexión.
