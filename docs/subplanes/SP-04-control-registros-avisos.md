# SP-04 · Control · Registros, correcciones, avisos y perfil

**Objetivo:** las pestañas Registros y Avisos de Control, y el PIN del kiosco en Perfil, iguales a la web:
- **Registros:** las jornadas por periodos de 14 días, con sus marcajes, lugar y estado.
- **Correcciones:** pedir una corrección («olvidé marcar» o corregir un marcaje) y ver cómo va.
- **Avisos:** la campana del panel, con número de no leídos en la pestaña. Quien administra enciende o apaga los avisos automáticos de la empresa.
- **Perfil:** cambiar el PIN del kiosco.

**Criterio de terminado:** flujos probados en Android e iOS contra `scripts/control-falso.js`.
**Estado:** ✅ App (compartido + Android + iOS). Los cambios de backend (C1–C4) siguen propuestos y esperan aprobación; la parte offline espera la decisión P7.

## Lo que dice el backend
Fuentes: `routes/jornada.js` (`/mis-registros`, `/correcciones`), `routes/avisos.js`, `routes/cuenta.js` (`/pin`), `utils/avisos.js`. Web: `paginas/jornada/MisRegistros.jsx`.

| Endpoint | Respuesta | Notas |
|---|---|---|
| `GET /jornada/mis-registros?desde&hasta` | `{desde, hasta, jornadas[{fecha, abierta, sin_salida, resumen, marcajes}]}` | Por omisión los últimos 14 días; máximo 62. Más reciente primero. `resumen` en camelCase |
| `POST /jornada/correcciones` `{tipo, fecha, hora, motivo, id_marcaje_original?}` | 201 | `FUTURO`, `MUY_ANTIGUO` (> 31 días), `NO_EXISTE`, `DATOS_INVALIDOS` (motivo < 5 letras) |
| `GET /jornada/correcciones/mias` | `{correcciones[{id, tipo, hora_local, fecha_local, motivo, estado, comentario, original}]}` | Últimas 50; `estado`: pendiente · aprobada · rechazada |
| `GET /avisos` | `{no_leidos, avisos[{id, tipo, titulo, texto, enlace, leido, creado_en}]}` | Últimos 40 |
| `POST /avisos/leidos` `{ids}` o `{todos: true}` | `{ok}` | |
| `GET/PUT /avisos/preferencias` | `{plan, canales, tipos[{id, titulo, cuando, activo}]}` | Solo dueño y administradores (`SIN_PERMISO`) |
| `POST /cuenta/pin` `{pin, contrasena}` | `{ok, numero_empleado}` | 4 a 6 números, ni repetidos ni seguidos (`PIN_DEBIL`); `CONTRASENA` |

## Checklist

### Compartido ✅
- [x] Modelos: `MisRegistros`, `JornadaDia`, `Correccion`, `EstadoCorreccion` (con texto y tono), `ListaAvisos`, `Aviso`, `PreferenciasAvisos`.
- [x] `JornadaApi`: `misRegistros`, `misCorrecciones`, `pedirCorreccion`. `AvisosApi`: lista, leídos, todos, preferencias. `AuthApi.cambiarPin`.
- [x] `RegistrosViewModel`: periodos de 14 días (anterior / siguiente sin pasar de hoy), formulario de corrección con las mismas validaciones que la web y el servidor, y errores del servidor dentro del formulario.
- [x] `AvisosViewModel`: insignia («99+»), marcar leído al abrir (optimista), «marcar todo» (regresa si falla), preferencias para administradores (regresan si no se guardan), «hace 5 min / ayer / vie 4 dic».
- [x] `destinoDe(enlace)`: `/panel/mis-registros` → Registros, `/panel/marcar` → Hoy, lo demás → navegador (panel web).
- [x] `PinViewModel` + `errorDePin` (mismas reglas que el servidor).
- [x] Textos: `fechaCorta`, `textoRango`, `textoJornada`, `etiquetasJornada`, `tonoMarcaje`, `haceCuanto`.
- [x] Pruebas: `RegistrosViewModelTest` (6), `AvisosViewModelTest` (5), `PinViewModelTest` (4), `TextosRegistrosTest` (2), `DestinoTest` (1).

### Android ✅
- [x] `registros/RegistrosContenido.kt`: periodo, correcciones, tarjetas por jornada, lápiz «Corregir» en cada marcaje (menos los que ya son corrección), hoja con tipo, fecha (DatePicker limitado al último mes), hora (TimePicker 24 h) y motivo.
- [x] `avisos/AvisosContenido.kt`: lista, punto de no leído, «Marcar todo como leído», interruptores de preferencias (administradores).
- [x] Insignia en la pestaña Avisos (`BadgedBox`). Se recarga al volver a la app, al abrir la pestaña y cada 2 min.
- [x] Perfil: «PIN del kiosco» (hoja con PIN, confirmación y contraseña).
- [x] Componentes con tono movidos a `jornada/Tonos.kt`; `Registro` acepta una acción al final.
- [x] Probado en el emulador: corrección de una salida olvidada → «Por revisar» → aprobada (servidor falso) → aviso → abre Registros con la salida nueva; preferencias como administrador; PIN débil rechazado y PIN nuevo guardado.

### iOS ✅
- [x] `Registros/RegistrosView.swift` (formulario en `Form` con `Picker`, `DatePicker` de fecha y hora en la zona de la empresa).
- [x] `Avisos/AvisosView.swift`, insignia con `.badge`, recarga al volver y cada 2 min.
- [x] `Inicio/PinView.swift` desde Perfil.
- [x] `Comun/Tonos.swift` (etiquetas, mensajes y fila de marcaje compartidos con Hoy).
- [x] `InicioView` se recrea por persona (`.id`) para que los avisos no pasen de una sesión a otra.
- [x] Pruebas de interfaz `ControlUITests/FlujoRegistrosUITests` (2) en verde, junto con la de Hoy.
- [x] El error del formulario de corrección va arriba (abajo quedaba fuera de la vista; lo encontró la prueba de interfaz).

## Pruebas con el backend real (empresa ficticia) ✅
Entorno en [`scripts/pruebas-locales`](../../scripts/pruebas-locales/README.md): backend real de Control + MySQL en Docker + «Empresa Demo» creada con la API real.

| Flujo | Android | iOS |
|---|---|---|
| Login, aviso de ubicación, entrada en geocerca | ✅ | ✅ (sesión y Hoy) |
| QR real del kiosco por enlace (descanso, y entrada de quien solo marca en kiosco) | ✅ | — (mismo código compartido) |
| Marcaje fuera de zona (a 3983 m) | ✅ | — |
| Corrección → aprobada por el administrador → aviso → Registros | ✅ | ✅ |
| Dos pasos con código TOTP real | ✅ | ✅ |
| Contraseña temporal → crear la propia | ✅ | — (probado en iOS con el servidor falso) |
| Preferencias de avisos (administrador) y PIN del kiosco → validado en `/kiosco/identificar` | ✅ | — (probado en iOS con el servidor falso) |

Hallazgos:
- **Backend (menor):** el mensaje dice «Inicio de descanso registrada» / «Fin de descanso registrada»; debería concordar en género («registrado»). Viene de `routes/jornada.js`.
- **Android (menor):** con el teclado abierto, los botones de la hoja de corrección quedan bajo el teclado; hay que cerrarlo o desplazarse.
- El login recuerda el último correo (correcto); en pruebas automáticas hay que borrarlo antes de escribir.

## Pendientes

### Backend (necesitan aprobación) → [backend-changes/control.md](../../backend-changes/control.md)
| # | Cambio | Para qué | Estado |
|---|---|---|---|
| C1 | `POST /auth/renovar` + refresh token | No pedir contraseña cada 12 h | Propuesto. La app sigue cerrando sesión cuando vence |
| C2 | `id_cliente` idempotente en `/jornada/marcar` | Reintentos seguros | Propuesto. Lo usa la cola offline (SP-05) |
| C3 | Marcaje diferido (`origen: sin_conexion`) | Marcar sin señal | Propuesto; **espera la decisión P7** |
| C4 | `POST/DELETE /api/dispositivos-push` | Push | Propuesto. Sin push, Avisos se consulta cada 2 min |

### Usuario
- Aprobar C1–C4 (o decir cuáles no).
- P7: ¿se aceptan marcajes sin conexión «en revisión»?

### Notas
- El panel web en `local` no tiene puerto fijo: los avisos que abren el navegador apuntan a `http://localhost:5200/panel/…` en el sabor `local` (en producción, `https://control.avantcode.mx/panel/…`).
- El selector de fecha de Android sale en el idioma del teléfono (el emulador está en inglés).
- `rememberModalBottomSheetState` está marcado como obsoleto en esta versión de Material 3; se deja con `@Suppress` hasta que el reemplazo se estabilice.

## Registro
- **2026-12-06:** compartido, Android e iOS. Servidor falso con historial de 2 semanas, correcciones, avisos, preferencias, PIN y `POST /api/falso/resolver`. Ver [BITACORA](../BITACORA.md).
