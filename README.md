# AvantCode Native

Apps 100 % nativas de **AvantCode Control** y **AvantCode Academy** para iOS y Android.

- Núcleo compartido: **Kotlin Multiplatform** (`core/`, `apps/*/shared`)
- iOS: **Swift + SwiftUI** (`apps/*/iosApp`)
- Android: **Kotlin + Jetpack Compose** (`apps/*/androidApp`)

Un solo monorepo porque las dos apps comparten red, sesión, almacenamiento y tokens de diseño.

## Documentación

| Documento | Para qué |
|---|---|
| [CLAUDE.md](CLAUDE.md) | Reglas de trabajo, Definition of Done, MCP y skills |
| [docs/PLAN-MAESTRO.md](docs/PLAN-MAESTRO.md) | Visión, UX por app y roadmap |
| [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md) | Estructura, capas, librerías y decisiones técnicas |
| [docs/DISENO.md](docs/DISENO.md) | Tokens, tema y reglas de UI nativa |
| [docs/ESTADO.md](docs/ESTADO.md) | Dónde vamos: subplanes y **todos** los pendientes |
| [docs/BITACORA.md](docs/BITACORA.md) | Registro fechado de lo que se hizo |
| [docs/subplanes/](docs/subplanes/) | Un archivo por objetivo (SP-00, SP-01…) |
| [backend-changes/](backend-changes/) | Cambios que las apps piden a cada API |

## Verificar la Mac

```bash
./scripts/verificar-entorno.sh   # resumen rápido
kdoctor                          # diagnóstico oficial de KMP
```

## Estructura

```
core/{network,auth,storage,common,designsystem}   # KMP compartido
apps/control/{shared,androidApp,iosApp}           # Control (primera app)
apps/academy/{shared,androidApp,iosApp}           # Academy
build-logic/  backend-changes/  scripts/  docs/
```

## Comandos

```bash
./gradlew testAndroidHostTest                       # pruebas del código compartido
./scripts/backend-local.sh                          # conecta el emulador con los backends de la Mac
./gradlew :apps:control:androidApp:installLocalDebug # Control contra el backend local (:5200)
node scripts/control-falso.js                       # backend falso de Control (login, 2FA, jornada, registros, avisos: ver SP-03 y SP-04)
./gradlew :apps:academy:androidApp:installProdDebug # Academy en el emulador (prod)

# iOS (Xcode 27.2 + `brew install xcodegen`)
cd apps/control/iosApp && xcodegen && open Control.xcodeproj   # esquema «Control» (prod) o «Control Local» (:5200)
xcodebuild -project apps/control/iosApp/Control.xcodeproj -scheme "Control Local" \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' test  # prueba de interfaz (requiere control-falso.js)
./gradlew iosSimulatorArm64Test                     # pruebas del código compartido en el simulador
```

## Pruebas con el backend real (empresa ficticia)

Levanta el backend web de Control contra un MySQL aislado en Docker (sin instalar MySQL) y siembra la empresa «Empresa Demo» con datos ficticios. Detalle completo en [scripts/pruebas-locales/README.md](scripts/pruebas-locales/README.md).

```bash
# Requisitos: Docker Desktop abierto y el repo web en ~/Projects/Avantcode/Apps/web/avantcode-control
./scripts/pruebas-locales/entorno.sh arriba    # MySQL (127.0.0.1:3307) + backend (:5200) + panel web (:1063)
./scripts/pruebas-locales/entorno.sh sembrar   # empresa, sucursales, turno, kiosco y 5 personas (1 vez)
node scripts/pruebas-locales/codigo-2fa.js     # código 2FA actual de empleado2
node scripts/pruebas-locales/nuevo-kiosco.js   # código de activación para probar el modo kiosco
./scripts/pruebas-locales/entorno.sh abajo     # detiene todo y conserva los datos
./scripts/pruebas-locales/entorno.sh borrar    # detiene y borra la base y los secretos generados
```

- Cuentas `dueno@`, `admin@`, `empleado1@`…`empleado4@ejemplo.mx`; contraseña `Prueba2026x` (empleado2 tiene 2FA, empleado4 solo marca en kiosco).
- Usa el puerto 5200, igual que `control-falso.js`: corre solo uno a la vez. Instala siempre las variantes **Local** (`installLocalDebug`, esquema «Control Local» / `mx.avantcode.control.local`), nunca la de prod.
- Logs en `$TMPDIR/avantcode-pruebas/`. Los correos no se envían (sin SMTP): se imprimen en el log del backend.
- Prueba de interfaz de iOS contra este entorno (`FlujoEmpresaDemoUITests`): ver el comando en el README de `scripts/pruebas-locales/`.

Versiones: `gradle/libs.versions.toml`. Convención de módulos: `build-logic/`. Detalles en [SP-01](docs/subplanes/SP-01-esqueleto.md).
