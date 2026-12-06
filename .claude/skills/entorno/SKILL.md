---
name: entorno
description: Levanta el entorno de pruebas con el backend REAL de Control (MySQL en Docker + backend :5200 + panel :1063 + Empresa Demo) y conecta el emulador Android. Úsala antes de probar contra el backend real, o cuando el usuario pida levantar, apagar o reiniciar el entorno.
argument-hint: "[arriba|abajo|borrar|kiosco|2fa]"
---

# /entorno

Todo desde la raíz del repo. Detalle completo: `scripts/pruebas-locales/README.md`.

## Sin argumento o `arriba`
1. **Docker:** `docker info >/dev/null 2>&1`. Si falla, pide al usuario que abra Docker Desktop y detente.
2. **Puerto 5200 libre:** `lsof -iTCP:5200 -sTCP:LISTEN`.
   - Si lo ocupa `control-falso.js`, avisa y pregunta antes de detenerlo: los dos usan el mismo puerto.
   - Si ya responde el backend real (`curl -sf localhost:5200/api/salud`), salta al paso 4.
3. `./scripts/pruebas-locales/entorno.sh arriba`
4. **Sembrar solo si hace falta:** si no existe `scripts/pruebas-locales/.secretos-2fa.json`, la base está vacía. Corre `./scripts/pruebas-locales/entorno.sh sembrar`.
5. **Android:** si `adb devices` muestra un equipo, corre `./scripts/backend-local.sh` (hay que repetirlo cada vez que arranca el emulador).
6. Informa en 3 líneas:
   - Backend :5200 ✓/✗ y panel http://localhost:1063.
   - Las cuentas `@ejemplo.mx` y su contraseña están en el README de pruebas. No copies la contraseña en otros docs.
   - Apps: Android `installLocalDebug` (`mx.avantcode.control.local`); iOS, esquema «Control Local».

## `abajo` / `borrar`
- `abajo`: `./scripts/pruebas-locales/entorno.sh abajo` (conserva los datos).
- `borrar`: **pide confirmación primero**, porque borra la base y los secretos generados. Luego `./scripts/pruebas-locales/entorno.sh borrar`.

## `kiosco`
`node scripts/pruebas-locales/nuevo-kiosco.js` → código de activación de 8 caracteres. Sirve una sola vez y vale 24 h.

## `2fa`
`node scripts/pruebas-locales/codigo-2fa.js` → código TOTP actual de empleado2.

## Reglas
- Nunca apuntes nada a producción ni abras la app de prod.
- Si algo falla, revisa los logs en `$TMPDIR/avantcode-pruebas/` (`backend.log`, `frontend.log`) antes de reintentar.
