# Estado del proyecto

**Actualizado:** 2026-12-06 · **Sprint actual:** 5 · **Subplan activo:** [SP-05](subplanes/SP-05-control-kiosco-config.md) (Control: kiosco, app-config, offline, push)
Única fuente de estado y pendientes. Lo ya hecho está en [BITACORA.md](BITACORA.md).

## Subplanes
| ID | Objetivo | Estado |
|---|---|---|
| [SP-00](subplanes/SP-00-entorno.md) | Entorno de la Mac y cuentas | 🟡 Mac ✅ · cuentas ⏳ (P3–P5) |
| [SP-01](subplanes/SP-01-esqueleto.md) | Monorepo, `core:*`, apps «hola», CI | 🟡 Android e iOS ✅ · CI escrito sin correr (P3) |
| [SP-02](subplanes/SP-02-control-auth.md) | Control · Autenticación | ✅ Face ID solo falta en un iPhone real (P9) |
| [SP-03](subplanes/SP-03-control-hoy.md) | Control · Hoy y marcaje (GPS / QR) | ✅ App · backend B1–B3 por aprobar |
| [SP-04](subplanes/SP-04-control-registros-avisos.md) | Control · Registros, correcciones, avisos, perfil | ✅ App · backend C1–C4 por aprobar |
| [SP-05](subplanes/SP-05-control-kiosco-config.md) | Control · Kiosco, app-config, offline, push, diseño y accesibilidad | 🟡 Kiosco, app-config, `/tokens-web` y auditoría de todas las pantallas ✅ · faltan íconos · offline y push bloqueados |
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
| Pruebas del compartido | ✅ 107 en verde (`testAndroidHostTest` e `iosSimulatorArm64Test`) |
| Pruebas de interfaz iOS | ✅ Jornada, Registros (2), Seguridad (2), Empresa Demo (3, con kiosco) |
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
| P7 | Decidir si se aceptan marcajes sin conexión «en revisión» | U | Cola offline de SP-05 (con C2–C3) |
| P9 | Probar en un teléfono real: Face ID / huella y escanear el QR con la cámara | U | Cierre real de SP-02 y SP-03 |
| P10 | Cuenta de Firebase (FCM) y llave APNs | U | Push de SP-05 (con C4–C5) |
| P11 | Decisiones de diseño (ver [DISENO.md](DISENO.md#brechas-conocidas-revisar-con-tokens-web)): escala de radios (web 12/20/24/32; Academy `sitio.css` 12/20/28/40; app tiene `chico` 8 sin par web), empaquetar Inter y escala tipográfica/tracking, modo oscuro. Nuevas de `/tokens-web` 2026-12-06: colores de estado (la web los tiene en `control.css`: #b42318 / #0b655d / #8a5a00 con fondos claros; la app usa otros), acentos `teal`/`violeta`, altura estándar de botón (hoy 48–64), espacio `xxs` = 2 | U | Auditoría de diseño de SP-05 |
| B1–B3 | Aprobar cambios de backend del SP-03: enlaces de la app (AASA / assetlinks), `metodo = 'app'`, GPS falso | U | Abrir el QR en la app; reportes por método |
| C1–C4 | Aprobar cambios de backend del SP-04: renovar sesión, `id_cliente`, marcaje sin conexión, registro de push | U | Sesión larga, offline y push de SP-05 |
| C5–C6 | Envío de push y `GET /app-config` real | U (backend) | Push y versión mínima reales |
| T1 | Corregir en el backend «Inicio de descanso registrada» → «registrado» | U (repo web) | Mensaje correcto en web y apps |
| — | SP-05: íconos de Control y Academy | C | Cierre de SP-05 |
| P14 | Probar en un iPhone real el lector QR con la cámara negada (mensaje + «Abrir ajustes»); el simulador no tiene cámara. Se suma a P9 | U | Cierre del punto i10 de la auditoría |
| — | Mostrar en Perfil el aviso de «contraseña cambiada/creada» (`TEXTO_CONTRASENA_CAMBIADA`/`CREADA` ya en `TextosPerfil.kt`) y alinear `subtituloContrasena(false)` con `MiCuenta.jsx` | C | Mensajes iguales a la web |
| — | `con_contrasena` solo llega con `/auth/yo`: tras un login normal la app no sabe si la persona tiene contraseña (igual que la web). Valorar pedirlo al backend en el login | U (backend) | «Primero crea una contraseña» siempre fiable |

Detalle de cada cambio de backend: [backend-changes/control.md](../backend-changes/control.md) y [academy.md](../backend-changes/academy.md).

## Siguiente paso
- **Claude:** SP-05: íconos de Control y Academy (adaptive icon y AppIcon); después, el aviso de contraseña cambiada en Perfil.
- **Usuario:** P13 (protección de `nativa`); P4/P5 (cuentas de tienda, tardan días); decidir P7 y P11 (ahora incluye colores de estado y altura de botón); aprobar B1–B3 y C1–C4. Para subir los cambios: `/subir-cambios`.
