# Estado del proyecto

**Actualizado:** 2026-12-12 · **Sprint actual:** 5 · **Subplan activo:** [SP-05](subplanes/SP-05-control-kiosco-config.md) (Control: kiosco, app-config, offline, push)
Única fuente de estado y pendientes. Lo ya hecho está en [BITACORA.md](BITACORA.md).

## Subplanes
| ID | Objetivo | Estado |
|---|---|---|
| [SP-00](subplanes/SP-00-entorno.md) | Entorno de la Mac y cuentas | 🟡 Mac ✅ · cuentas ⏳ (P3–P5) |
| [SP-01](subplanes/SP-01-esqueleto.md) | Monorepo, `core:*`, apps «hola», CI | 🟡 Android e iOS ✅ · CI escrito sin correr (P3) |
| [SP-02](subplanes/SP-02-control-auth.md) | Control · Autenticación | ✅ Face ID solo falta en un iPhone real (P9) |
| [SP-03](subplanes/SP-03-control-hoy.md) | Control · Hoy y marcaje (GPS / QR) | ✅ App · B2–B3 programados (rama local); B1 espera P4 |
| [SP-04](subplanes/SP-04-control-registros-avisos.md) | Control · Registros, correcciones, avisos, perfil | ✅ App · C1–C4 programados (rama local) |
| [SP-05](subplanes/SP-05-control-kiosco-config.md) | Control · Kiosco, app-config, offline, push, diseño y accesibilidad | 🟡 Todo ✅ salvo el push real (P10 + C5). Backend en rama local `app-nativa/control`, sin subir |
| SP-06 | Control · Beta y publicación | ⏳ |
| SP-07 | Academy · Autenticación y cuenta | ⏳ |
| SP-08 | Academy · Catálogo e inscripción | ⏳ |
| SP-09 | Academy · Reproductor, progreso, certificados | ⏳ |
| SP-10 | Academy · Exámenes y prácticas nativas | ⏳ |
| SP-11 | Academy · Práctica de código, push, offline, beta | ⏳ |
| SP-12 | Academy · Publicación (v2: descargas, IAP) | ⏳ |

## Indicadores
| Área | Estado |
|---|---|
| Pruebas del compartido | ✅ 155 en verde (`testAndroidHostTest` e `iosSimulatorArm64Test`) |
| Pruebas de interfaz iOS | ✅ Jornada, Registros (2), Seguridad (2), Empresa Demo (4, con kiosco y rechazados) |
| Entorno | ✅ macOS 27.2.1 · Xcode 27.2 · simulador iOS 27.2 · Android Studio 2026.2 · SDK 37 · XcodeGen 2.49 |
| Repo git | Rama `nativa` en [cris1059/apps](https://github.com/cris1059/apps) (público). `main` es la versión Capacitor archivada y no se toca |

## Pendientes
Responsable **U** = usuario (decisión, cuenta o aprobación) · **C** = Claude.

| # | Pendiente | Resp. | Destraba |
|---|---|---|---|
| ~~P3~~ | ~~`gh auth login` y repo remoto~~ ✅ 2026-12-06 | — | — |
| ~~P12~~ | ~~CI en la rama `nativa`~~ ✅ 2026-12-06 (`ci.yml` corre con push a `nativa` y con pull requests) | — | — |
| P13 | Decidir si se protege `nativa` (PR obligatorio + CI en verde, sin aprobaciones). Lo configura el dueño del repo (`cris1059`): tu cuenta no es administradora | U | Que nada entre a `nativa` sin pasar el CI |
| P4 | Apple Developer Program (organización, D-U-N-S) y pasar el **Team ID** | U | TestFlight (SP-06), Associated Domains (B1), push APNs, liga a la App Store |
| P5 | Google Play Console (organización) | U | Publicación (SP-06) |
| P6 | Decidir pagos en Academy móvil (*reader app* recomendada o compras integradas) | U | SP-08 |
| ~~P7~~ | ~~Marcajes sin conexión~~ ✅ 2026-12-11: se aceptan y quedan «en revisión» | — | — |
| P9 | Probar en un teléfono real: Face ID / huella y escanear el QR con la cámara | U | Cierre real de SP-02 y SP-03 |
| P10 | Cuenta de Firebase (FCM) y llave APNs | U | Push de SP-05 (con C4–C5) |
| ~~P11~~ | ~~Decisiones de diseño~~ ✅ 2026-12-11: las apps siguen a la web (colores de estado de `control.css`, radios 12/20/24/32, altura de botón como token) y la beta va solo en tema claro | — | — |
| B1 | Enlaces de la app (AASA / assetlinks). B2–B3 aprobados 2026-12-11 y en programación | U (P4 + huella de Play) | Abrir el QR en la app |
| C1–C4, C6, C8, C9, B2, B3, T1 | ✅ Programados y probados en la rama local `app-nativa/control` de `web/avantcode-control` (sin commit). Resumen para revisar: [documento](https://claude.ai/artifact/Mcy9nAGnuVyrW791qs8SK7) | U (revisar y subir) | Que la app funcione con el backend de producción |
| P15 | Decidir si el panel muestra una alerta de «marcajes por revisar» en Inicio | U | Que nadie olvide revisar los marcajes sin conexión |
| P16 | Una jornada abierta varios días junta marcajes de días distintos (con datos de prueba, 127 h). Decidir si el backend cierra o separa la jornada por día | U (backend) | Horas correctas cuando alguien olvida marcar la salida |
| C5 | Envío de push (FCM / APNs) | U (P10) | Push real |
| P14 | Probar en un iPhone real el lector QR con la cámara negada (mensaje + «Abrir ajustes»); el simulador no tiene cámara. Se suma a P9 | U | Cierre del punto i10 de la auditoría |
| — | `con_contrasena` solo llega con `/auth/yo`: tras un login normal la app no sabe si la persona tiene contraseña (igual que la web). Valorar pedirlo al backend en el login | U (backend) | «Primero crea una contraseña» siempre fiable |

Detalle de cada cambio de backend: [backend-changes/control.md](../backend-changes/control.md) y [academy.md](../backend-changes/academy.md).

## Siguiente paso
- **Claude:** subir los cambios cuando el usuario lo indique (decidido 2026-12-12): PR del backend `app-nativa/control` → `main` del repo web y luego la app con `/subir-cambios`. Después preparar SP-06 (beta): firma, fichas, privacidad y cuenta demo (C7).
- **Usuario:** cuentas P4/P5 y P10 (en curso); fusionar el PR #4; P13; decidir P15 y P16.
