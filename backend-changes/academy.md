# Cambios de backend · AvantCode Academy

Repo: `web/avantcode-academy/backend` · Base: `api-academy.avantcode.mx/api`
Estado: **propuestos** (ninguno implementado).

| # | Cambio | Por qué | Sprint |
|---|---|---|---|
| A1 | `DELETE /auth/cuenta { contraseña }` — borra/anonimiza al alumno; conserva certificados emitidos como verificables (decidir política) | Apple 5.1.1(v): registro abierto exige borrar cuenta en la app | 7 |
| A2 | `apple-app-site-association` y `.well-known/assetlinks.json` en `academy.avantcode.mx` para `/verificar/*`, `/restablecer/*`, `/cursos/*`, `/certificados/*` | Abrir enlaces de correo en la app | 7 |
| A3 | `POST /auth/renovar` + refresh token | Sesión larga segura (hoy JWT de 7 días) | 7 |
| A4 | `POST /dispositivos-push` (token, plataforma, app: 'academy') + envío al activar inscripción, emitir certificado | Push | 11 |
| A5 | `GET /app-config` (versión mínima, flags, si se muestran cursos de pago) | Forzar actualización; controlar política de pagos por plataforma | 8 |
| A6 | Parámetro/flag para ocultar cursos de pago y la compra en clientes móviles (si se elige opción *reader app*) | Evitar rechazo 3.1.1 | 8 |
| A7 | (v2) Enlace de descarga de video de larga duración / licencia offline | Videos sin conexión | 12+ |
| A8 | (v2, si se elige IAP) Validación de recibos StoreKit 2 / Play Billing → activa inscripción | Compras integradas | 12+ |
