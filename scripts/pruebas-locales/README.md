# Pruebas con el backend real (empresa ficticia)

Backend **real** de Control (`web/avantcode-control`) corriendo en esta Mac, con MySQL **en Docker** y la empresa ficticia «Empresa Demo». Nada toca producción: base propia, claves generadas, sin correo.

```bash
./scripts/pruebas-locales/entorno.sh arriba    # MySQL (Docker, :3307) + backend (:5200) + panel web (http://localhost:1063)
./scripts/pruebas-locales/entorno.sh sembrar   # crea Empresa Demo (una vez)
./scripts/pruebas-locales/entorno.sh abajo     # detiene todo (conserva los datos)
./scripts/pruebas-locales/entorno.sh borrar    # detiene y borra la base
node scripts/pruebas-locales/codigo-2fa.js     # código de dos pasos de empleado2
node scripts/pruebas-locales/nuevo-kiosco.js   # código de activación de un kiosco nuevo (vale 24 h, un uso)
```

Las apps usan el sabor/esquema **local** (Android `mx.avantcode.control.local` con `./scripts/backend-local.sh`; iOS esquema «Control Local»). El servidor falso (`control-falso.js`) usa el mismo puerto 5200: no correr los dos a la vez.

## Cuentas (todas ficticias, `@ejemplo.mx`)
| Cuenta | Rol | Para probar |
|---|---|---|
| `dueno@ejemplo.mx` | dueño | Panel web: personas, sucursales, kioscos |
| `admin@ejemplo.mx` | administrador | Preferencias de avisos, resolver correcciones |
| `empleado1@ejemplo.mx` | empleado (app y kiosco) | Marcaje, correcciones, actividades (la siembra le crea 3) |
| `empleado2@ejemplo.mx` | empleado con dos pasos | 2FA (`codigo-2fa.js`) |
| `empleado3@ejemplo.mx` | empleado (solo app), contraseña temporal | Primer acceso |
| `empleado4@ejemplo.mx` | empleado (solo kiosco) | QR del kiosco |

Contraseña: `Prueba2026x` (empleado3 entra con la temporal `Temporal2026x` hasta crear la suya). Números de empleado 101–105.

**Sucursales:** Matriz (19.4326, −99.1332, 150 m) con «Kiosco Matriz» activo; Sucursal Norte. Turno Matutino L–V 09:00–18:00.
**QR del kiosco:** `curl -s localhost:5200/api/kiosco/estado -H "Authorization: Kiosco $(cat scripts/pruebas-locales/.llave-kiosco)"` → `qr`; enlace `https://control.avantcode.mx/panel/marcar?k=<qr>`.

Archivos con claves (no se suben a git): `.env`, `.secretos-2fa.json`, `.llave-kiosco` y `web/avantcode-control/backend/.env` (solo local).

## Pruebas automáticas de iOS contra este entorno
```bash
TEST_RUNNER_EMPRESA_DEMO=1 TEST_RUNNER_SECRETO_2FA=<secreto de .secretos-2fa.json> \
TEST_RUNNER_CODIGO_KIOSCO=$(node scripts/pruebas-locales/nuevo-kiosco.js | sed 's/.*: //') \
xcodebuild -project apps/control/iosApp/Control.xcodeproj -scheme "Control Local" \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' -only-testing:ControlUITests/FlujoEmpresaDemoUITests test
```

`testModoKiosco` activa el kiosco con ese código, marca con 105 + PIN 2580 (Administrador Demo; la siembra fija los PIN: 101 → 1357, 104 → 2468, 105 → 2580) y sale del modo kiosco. Cada código sirve una sola vez.

`testEmpleadoConCorreccionAprobada` y `testMarcajesRechazados` necesitan una siembra de menos de 14 días: Registros solo muestra ese periodo. Con una más vieja fallan aunque la app esté bien; hay que `borrar` y `sembrar` de nuevo (borra la base local).

## Probar el modo kiosco a mano
1. `node scripts/pruebas-locales/nuevo-kiosco.js` → código de 8 caracteres.
2. En la app **Local**, sin sesión: «Usar este equipo como kiosco» → escribir el código → Activar.
3. Número de empleado (101–105) + su PIN. Las personas crean su PIN en Perfil › PIN del kiosco.
4. Para salir: mantener presionado «AvantCode Control» arriba de la hora → confirmar.
