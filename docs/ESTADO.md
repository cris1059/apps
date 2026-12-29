# Estado del proyecto

**Actualizado:** 2026-12-29 · **Sprint actual:** 6 · **Subplan activo:** [SP-06](subplanes/SP-06-control-beta.md) (Control: beta y publicación)
Única fuente de estado y pendientes. Lo ya hecho está en [BITACORA.md](BITACORA.md).

## Subplanes
| ID | Objetivo | Estado |
|---|---|---|
| [SP-00](subplanes/SP-00-entorno.md) | Entorno de la Mac y cuentas | 🟡 Mac ✅ · cuentas ⏳ (P3–P5) |
| [SP-01](subplanes/SP-01-esqueleto.md) | Monorepo, `core:*`, apps «hola», CI | 🟡 Android e iOS ✅ · CI ✅ (corre en `nativa` y en los PR) |
| [SP-02](subplanes/SP-02-control-auth.md) | Control · Autenticación | ✅ Face ID solo falta en un iPhone real (P9) |
| [SP-03](subplanes/SP-03-control-hoy.md) | Control · Hoy y marcaje (GPS / QR) | ✅ App · B2–B3 programados (rama local); B1 espera P4 |
| [SP-04](subplanes/SP-04-control-registros-avisos.md) | Control · Registros, correcciones, avisos, perfil | ✅ App · C1–C4 programados (rama local) |
| [SP-05](subplanes/SP-05-control-kiosco-config.md) | Control · Kiosco, app-config, offline, push, diseño y accesibilidad | 🟡 Todo ✅ salvo el push real (P10 + C5). App fusionada en `nativa` (PR #5); backend en PR [avantcode-control#1](https://github.com/cris1059/avantcode-control/pull/1), abierto |
| [SP-06](subplanes/SP-06-control-beta.md) | Control · Beta y publicación | 🟡 Bloque A en curso (2026-12-15) |
| [SP-06B](subplanes/SP-06B-control-diseno-ux.md) | Control · Diseño, UX y paridad con la web (va antes de publicar) | ✅ 2026-12-16 · Pasos 1–7, C9 (compartir como texto), P27, P28 y lima en todos los diálogos de Android, verificados en Android e iOS. Fuera del subplan: C12 (aprobado, se programa con el despliegue) y P29 (antes de publicar) |
| SP-07 | Academy · Autenticación y cuenta | ⏳ |
| SP-08 | Academy · Catálogo e inscripción | ⏳ |
| SP-09 | Academy · Reproductor, progreso, certificados | ⏳ |
| SP-10 | Academy · Exámenes y prácticas nativas | ⏳ |
| SP-11 | Academy · Práctica de código, push, offline, beta | ⏳ |
| SP-12 | Academy · Publicación (v2: descargas, IAP) | ⏳ |

## Indicadores
| Área | Estado |
|---|---|
| Pruebas del compartido | ✅ 245 de Control + 9 de `core` en verde (`testAndroidHostTest`, 2026-12-27; `iosSimulatorArm64Test`, 2026-12-29) |
| Pruebas de interfaz iOS | ✅ Jornada, Registros (2), Seguridad (2), Empresa Demo (4, con kiosco y rechazados; 4/4 el 2026-12-29) |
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
| C1–C4, C6, C8, C9, B2, B3, T1 | ✅ Programados y probados; en el PR [avantcode-control#1](https://github.com/cris1059/avantcode-control/pull/1) (abierto, sin conflictos). **Respaldar la base de producción antes de desplegar:** las migraciones corren solas al arrancar (`server.js`). Detalle: [documento](https://claude.ai/artifact/68eJ4GGtfdT6XVruAMQY3v) | U (fusionar y desplegar) | **Bloquea la beta:** la app fusionada ya usa `/auth/renovar`, `id_cliente` y `/app-config` |
| C7, C10, C11 | Propuestos 2026-12-14 (empresa de revisión, kiosco de revisión, texto de prueba vencida) en [control.md](../backend-changes/control.md) | U (aprobar) | Publicación. Para la beta basta una empresa de revisión creada a mano en el panel |
| P15 | Decidir si el panel muestra una alerta de «marcajes por revisar» en Inicio | U | Que nadie olvide revisar los marcajes sin conexión |
| P16 | Jornadas sin salida: juntan marcajes de días distintos y pueden impedir la entrada del día siguiente. Propuesta escrita como **C13** en [control.md](../backend-changes/control.md); falta aprobarla y confirmar el margen de 6 h | U (aprobar) | Horas correctas cuando alguien olvida marcar la salida |
| C5 | Envío de push (FCM / APNs) | U (P10) | Push real |
| P14 | Probar en un iPhone real el lector QR con la cámara negada (mensaje + «Abrir ajustes»); el simulador no tiene cámara. Se suma a P9 | U | Cierre del punto i10 de la auditoría |
| ~~P27~~ | ~~«Distancia a tu zona» para el admin~~ ✅ 2026-12-16: desde Equipo dice «Distancia a la zona» | — | — |
| ~~P28~~ | ~~«En su zona» en correcciones sin ubicación~~ ✅ 2026-12-16: se oculta en el detalle y en las listas | — | — |
| P29 | Proveedor de mosaicos del mapa en Android antes de producción (la política de `tile.openstreetmap.org` no permite apps con mucho uso) | U | Publicar con el mapa de Hoy |
| ~~D5~~ | ~~Compartir el periodo~~ ✅ 2026-12-16: como texto con la hoja del sistema; PDF y CSV quedan para después | — | — |
| C12 | `periodo.minutos_programados` en `/jornada/mis-registros` ([control.md](../backend-changes/control.md)). **Aprobado 2026-12-16**; se programa junto con el despliegue del backend, y luego la barra de horas esperadas en Registros | Claude (con el despliegue) | Barra de horas en Registros |
| — | `con_contrasena` solo llega con `/auth/yo`: tras un login normal la app no sabe si la persona tiene contraseña (igual que la web). Valorar pedirlo al backend en el login | U (backend) | «Primero crea una contraseña» siempre fiable |

Detalle de cada cambio de backend: [backend-changes/control.md](../backend-changes/control.md) y [academy.md](../backend-changes/academy.md).

### Camino a la beta (análisis 2026-12-15)
Beta = TestFlight externo + Play prueba interna con la empresa piloto. Lo que **bloquea**: (1) desplegar el backend; (2) P4 y P5; (3) una empresa de revisión en producción (a mano basta: TestFlight externo pasa revisión de Apple); (4) bloque A del SP-06; (5) las decisiones P18, P21, P22, P24 y P25 (P16 recomendada antes de la piloto). **No bloquean:** push (P10/C5), B1, C11, iPad, baja de cuenta y reporte de fallas. P9/P14 son criterio de **salida** de la beta.

| # | Decisión del SP-06 (detalle y recomendación en el subplan) | Resp. | ¿Bloquea la beta? |
|---|---|---|---|
| P17 | Distribución en iOS (pública, no listada o Custom App) | U | No (publicación) |
| P18 | Empresa piloto: cuál, personas, equipos, coordinador | U | **Sí** |
| P19 | Reporte de fallas (Sentry, Crashlytics o ninguno) | U | No, pero conviene |
| P20 | iPad en la versión 1 | U | No |
| P21 | ✅ Nombre 2026-12-27: «AvantCode Control» en tienda y «Control» bajo el ícono (el completo se corta). Falta confirmar la categoría (recomendada: Negocios) | U | Solo la categoría |
| P22 | Aviso de privacidad que nombre la app | U | **Sí** |
| P23 | «Pedir la baja de mi cuenta» en Perfil | U | No |
| P24 | Versión `1.0.0` desde la beta (aplicada en el bloque A como recomendación; se cambia en un solo lugar) | U | **Sí** |
| P25 | Llave de subida de Android: dónde vive y su respaldo; ¿firma el CI? | U | **Sí** |
| P26 | Cuenta de revisión: roles y reinicio nocturno | U | No (con C7) |

## Siguiente paso
**Enfoque acordado (2026-12-15): primero todo lo que es código de nuestro lado.** Lo externo (cuentas de Apple y Google, publicación, despliegue, piloto) sigue pendiente y lo lleva el usuario por fuera; se atiende al final.

**Ahora:** SP-06B ya está en `nativa` (PR #6, 2026-12-27). La corrección de TalkBack y el nombre bajo el ícono están en la rama `sp-06/talkback-secretos`, con PR abierto hacia `nativa`. Sigue: fusionarlo (usuario) y aprobar C7, C10, C11 y C13.

**Código de nuestro lado (lo hace Claude):**
- [x] Versión, firma de Android, `PrivacyInfo.xcprivacy`, release local en iOS, prueba de R8, textos sin invitación a contratar, enlaces legales, CI de release, borrador de ficha y notas.
- [x] Ubicación aproximada: revisado en el código. Las dos plataformas aceptan la primera lectura (unos 2 km) y el servidor la guarda como aproximada, sin validar la geocerca. Opcional: avisar en Hoy que la ubicación es aproximada.
- [x] La siembra (`sembrar-empresa.js`) crea el historial de empleado1 relativo a hoy: rechazados, «en revisión» y correcciones aprobadas. `testMarcajesRechazados` ya no depende de datos del 12 de diciembre. La siembra también fija los PIN del kiosco. Comprobado con una base nueva: `FlujoEmpresaDemoUITests` 4/4.
- [x] TalkBack leía en voz alta la contraseña y el PIN ocultos: corregido y comprobado el 2026-12-27 (BITACORA).
- [x] Nombre bajo el ícono igual en las dos plataformas: «Control» (2026-12-27).
- [ ] Programar C7, C10, C11 y C13 en la rama del backend (esperan aprobación).
- [ ] Capturas de tienda con Empresa Demo y ensayo de revisión (A7) con el backend local.

**Externo (lo lleva el usuario; sigue pendiente):** respaldar la base y desplegar el backend (PR #1); P4/P5 y P10; P17–P20, P22–P26; App Store Connect, Play Console y TestFlight; empresa piloto.
