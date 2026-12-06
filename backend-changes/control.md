# Cambios de backend · AvantCode Control

Repo: `web/avantcode-control/backend` · Base: `control.avantcode.mx/api`
Estado: **propuestos** (ninguno implementado). Se programan en el sprint indicado.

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
| C7 | Cuenta demo para revisión de App Store / Play (empresa de prueba) accesible aunque `ABIERTO` ≠ 1 | Apple/Google necesitan entrar | 6 |

Notas:
- El modo kiosco nativo usa los endpoints existentes (`/kiosco/activar`, `/kiosco/estado`, `/kiosco/identificar`, `/kiosco/marcar`); no requiere cambios.
- CORS no aplica a apps nativas.
