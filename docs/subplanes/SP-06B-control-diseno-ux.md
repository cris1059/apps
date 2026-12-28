# SP-06B · Control · Diseño, UX y paridad con la web

**Objetivo:** el empleado y el kiosco tienen en el celular todo lo que ven en la web, con el lenguaje visual de la web traducido a patrones nativos. Quien administra puede resolver lo urgente desde el celular, y para lo demás la app le dice que entre a la web.
**Criterio de terminado:** cada brecha de la tabla «Alcance» está hecha o descartada con su razón, y cada pantalla se verificó en Android **y** en iOS contra el backend real (Empresa Demo).
**Estado:** ✅ Cerrado el 2026-12-16. Fuera de este subplan quedan C12 (aprobado, se programa con el despliegue del backend) y P29 (proveedor de mosaicos antes de publicar), en `docs/ESTADO.md`.

Va antes de la publicación (SP-06 bloque B). Lo que se pidió el 2026-12-15:
- La web se queda como está (`../../web/avantcode-control`).
- Al presionar: color lima de la marca. Destellos: solo al marcar.
- Admin: solo lo más importante y que tenga sentido en el celular, más un modal que lleve a la web.

## Análisis (2026-12-15)
Se hizo con cuatro agentes: empleado y kiosco, admin, diseño, y referencias de apps modernas. Lo principal:

**Empleado.**
- La web **no** le muestra al empleado calendario, festivos, horas extra, retardos ni costos (`Layout.jsx:62-95`, `EntradasSalidas.jsx:91`). Por eso eso no es brecha de la app.
- Las brechas reales son el mapa y la geocerca, activar los dos pasos, el detalle de un marcaje y las actividades.

**Kiosco.** Está completo frente a la web. Solo cambia el detalle visual.

**Admin.**
- `GESTIONAN = dueno, administrador, rh, supervisor` (`jornada.js`). El servidor filtra al supervisor por su sucursal.
- Nadie resuelve lo propio, salvo el dueño (403 `PROPIA`).
- La app hoy solo usa `esAdministrador` (dueño y administrador) para las preferencias de avisos.

**Diseño.**
- La web no tiene estado presionado en lima. Su presionado es `scale(.98)` con `cubic-bezier(.22,.61,.36,1)` en 0.2 s.
- En iOS, el fondo de `BotonPrincipal` y `BotonMarcar` no responde al toque, porque va fuera del `Button`.
- Android usa el ripple de Material.
- La web usa tarjetas de vidrio con un borde fino y una sombra suave, insignias con punto de 6 px, cifras grandes (`Cifra.jsx`), una línea de tiempo del día, lima al 20 % en los avisos sin leer y `prefers-reduced-motion`.

**Referencias.**
- Confirmar con una sola señal breve: hora, check y háptica. Nada de celebraciones largas (Apple HIG Feedback y Motion).
- Admin: bandeja de pendientes con hoja de detalle y botones explícitos. Deslizar para aprobar, solo con deshacer.
- Total de la semana arriba y días debajo (Jibble).
- El anillo de progreso **no** es un patrón confirmado de la industria.

## Alcance

### A · Sistema visual (las dos plataformas)
| # | Qué | Detalle |
|---|---|---|
| A1 | Tokens nuevos en `Tokens.kt` → `TemaAC.kt` / `Tema.swift` | Curva `--ac-ease`; duraciones (rápida 120 ms, normal 200 ms, hoja 350 ms); escala al presionar 0.97; sombra suave de tarjeta y borde fino; texto sobre oscuro .62 y .36; insignias de la web (éxito `#E4F4EF`/`#0B655D`, aviso `#FFF1D2`/`#8A5A00`, error `#FDE8E7`/`#B3261E`, neutra, info violeta `#EFEAFE`/`#5B32D6`, si se aprueba D3); lima al 20 % para lo no leído; radio 14 de campo y 28 de hoja. |
| A2 | Botón presionado | Fondo lima `#D4FF3F` con texto `#161616` mientras está presionado, escala 0.97 con resorte y regreso en unos 200 ms. Primario y secundario. En iOS, un `ButtonStyle` propio; en Android, `interactionSource` (sin ripple gris). Háptica ligera solo en las acciones principales. |
| A3 | Destello al marcar | Al confirmar entrada, descanso o salida (app y kiosco): un check animado de 350 a 500 ms y un destello lima breve (de 6 a 12 chispas, menos de 600 ms) alrededor del botón, más la háptica de éxito que ya existe. No bloquea ni se repite. Con «reducir movimiento» solo queda el check fijo, el color y la háptica. |
| A4 | Componentes al estilo de la web | Insignia con punto. `Cifra` (valor de 28 en peso 600, números tabulares). Tarjeta con borde fino y sombra suave. Línea de tiempo del día (hora, tipo y lugar, insignia a la derecha, conector). Vacío centrado. Encabezado con la fecha en gris. Control segmentado. Insignia de pestaña negra en lugar de roja. |
| A5 | Movimiento | Las pantallas entran con fundido y 10 px de desplazamiento en unos 300 ms. Las hojas usan la curva propia. Todo respeta «reducir movimiento». |
| A6 | Igualar Android e iOS | Botón deshabilitado con `OpacidadesAC.deshabilitado` en las dos. Etiquetas a 14. Etiquetas de jornada que se envuelven también en iOS. Campo con estado de foco en iOS. Pestaña activa con lima en las dos. `Espacio.xxl` en iOS. |

### B · Distribución por pantalla
| # | Pantalla | Propuesta |
|---|---|---|
| B1 | Hoy | Arriba: saludo y empresa, y la fecha en gris. Tarjeta principal: reloj grande (peso 600, -0.04em), estado de la jornada y botón grande de la siguiente acción. Abajo: estado de la ubicación (precisión y dentro o fuera de zona) y un mapa pequeño (C1). Cifras «Tiempo hoy» y «Mi turno». Después, la línea de tiempo del día. |
| B2 | Registros | Arriba: control segmentado del periodo y cifras del total (jornadas y horas). Días agrupados por semana con insignias. Tocar un marcaje abre su hoja de detalle (C3). Solicitudes con su estado. |
| B3 | Avisos | Los no leídos con fondo lima al 20 % y punto. Cada aviso con su acción, que abre la pantalla nativa si existe. Vacío centrado. |
| B4 | Perfil | Secciones: Cuenta, Seguridad (contraseña, dos pasos, biometría, PIN), Permisos del equipo y Legal. |
| B5 | Kiosco | Mismas funciones. Reloj y QR con la jerarquía de la web, teclado con el estado presionado lima y destello al terminar. |

### C · Funciones que faltan (empleado)
| # | Qué | Prioridad | Notas |
|---|---|---|---|
| C1 | Mi ubicación en Hoy: mapa con mi punto, el círculo de la geocerca y la precisión, y un aviso antes de marcar («Estás a 240 m de Matriz: quedará fuera de tu zona») | Alta | Web `MiUbicacion.jsx`. La ubicación se lee solo mientras Hoy está abierta y en primer plano, igual que la web. Mapa: ver D1. |
| C2 | Activar y desactivar la verificación en dos pasos desde Perfil (QR, confirmar, códigos de respaldo) y mostrar su estado | Alta | Endpoints que ya existen: `POST /cuenta/dos-pasos/iniciar`, `/confirmar` y `/desactivar`. El QR se dibuja con el `CodigoQR` que ya existe. |
| C3 | Detalle de un marcaje (hoja): mapa, distancia, radio, precisión y «Abrir en Mapas» | Alta | Hay que agregar `geocerca` al modelo `Marcaje`: ya viene en `formatear()` del backend. |
| C4 | Notas completas del marcaje: ubicación simulada, «Validado por quien administra», «Sin conexión · llegó el …» | Media | Los datos ya llegan. |
| C5 | Mis actividades: Pendiente, En progreso, En revisión y Completada, con «Empezar» y «Enviar a revisión» | Media | `GET /actividades?vista=mias` y `PATCH /actividades/:id`. Ver D4. |
| C6 | Nombre del turno en «Mi turno» | Media | `Turno.nombre`. |
| C7 | Permisos del equipo en Perfil (ubicación y cámara, con su estado y «Abrir ajustes») | Media | |
| C8 | Rango libre de fechas en Registros (hasta 62 días) | Baja | |
| C9 | Compartir el periodo (PDF o texto) | Baja | Ver D5. |

No se hace:
- El aviso de prueba gratis: es un riesgo con la regla 3.1.1 de Apple.
- La marca de la empresa: la web tampoco la pinta.
- Calendario, horas extra y retardos para el empleado: la web tampoco se los muestra.

### D · Admin en la app (propuesta, **el usuario elige**)
Se muestra solo si `rol` está en `dueno`, `administrador`, `rh` o `supervisor`: una pestaña nueva, «Equipo». El empleado ve lo mismo de hoy.

| # | Función | Endpoints (ya existen) | Prioridad propuesta |
|---|---|---|---|
| F1 | Por revisar: marcajes sin conexión (validar o rechazar con motivo; GPS falso en rojo) | `GET /jornada/registros?estado=revision`, `POST /jornada/marcajes/:id/revisar` | 1 |
| F2 | Correcciones pendientes (aprobar o rechazar con comentario) | `GET /jornada/correcciones?estado=pendiente`, `POST /jornada/correcciones/:id/resolver` | 1 |
| F3 | Horas extra por aprobar | `GET /jornada/horas-extra?estado=pendiente`, `POST /jornada/horas-extra/resolver` | 2 |
| F4 | Equipo hoy: quién trabaja, está en descanso, ya salió o no ha entrado; retardos y fuera de zona | `GET /jornada/equipo` | 1 |
| F5 | Los avisos de gestión abren estas pantallas en lugar del navegador | `Destino.kt` (solo la app) | 1 |
| F6 | Modal «Más funciones en la web»: lista de lo que hay en el panel y botón para abrirlo | — | 1 |

Se queda en la web:
- Costos y nómina (datos sensibles).
- Reportes, Entradas y salidas por rango, Registros históricos, Cumplimiento y Bitácora.
- Empleados, Turnos, Sucursales y geocercas, y Calendario.
- Kioscos, Suscripción y la configuración completa.

La notificación push al admin espera P10 y C5 (externo).

### E · Pulido (guía de UI revisada con el usuario, 2026-12-15)
| # | Qué | Dónde |
|---|---|---|
| E1 | Vibración al marcar también en iOS (`sensoryFeedback`); Android ya vibra | Hoy y kiosco |
| E2 | Escala sutil al presionar en Android (`BotonAC`), igual que iOS (`EstiloBotonAC`); el presionado sigue en lima (D9) | Botones |
| E3 | Esqueletos con brillo mientras carga, en lugar del indicador que gira; sin brillo con «reducir movimiento» | Hoy, Registros y Avisos |
| E4 | Deslizar un aviso para marcarlo como leído, con alternativa accesible (acción del lector de pantalla) | Avisos |
| E5 | Avisos agrupados en «Hoy» y «Anteriores» | Avisos |
| E6 | Banner fijo arriba cuando falta el permiso de ubicación, con «Abrir ajustes», hasta que se resuelva | Hoy |
| E7 | Confirmar siempre antes de cerrar sesión (hoy solo pregunta si hay marcajes sin enviar), en las dos plataformas | Perfil |
| E8 | Tinta: los dos puntos lima no se ven sobre el gris claro; subir el contraste sin perder el lima | Reloj |
| E9 | Flecha `>` en las filas que abren algo («Cambiar contraseña», «PIN del kiosco», «Verificación en dos pasos») | Perfil |
| E10 | «Pedir corrección» de los rechazados a todo el ancho | Registros |
| E11 | La nota de cada marcaje (lugar, validación, sin conexión, llegada) queda apretada en una columna angosta: reacomodarla a todo el ancho de la fila | Registros |
| E12 | Fechas de los avisos con formato local («lun 14 dic, 6:00 p. m.») en lugar de «2026-12-14 a las 18:00» que manda el servidor | Avisos |
| E13 | «Tiempo hoy» y «Mi turno» con la misma altura | Hoy |

E7 a E13 salen de la revisión en Android del 2026-12-15. Prueba manual aparte: con TalkBack encendido, confirmar que el campo de contraseña no se lee (el árbol de accesibilidad muestra el texto; el campo es `OutlinedSecureTextField`).

Ya planeado en otros pasos: resumen de horas trabajadas contra esperadas con barra (paso 6, con el rango) y detalle del registro en hoja con mini mapa (paso 4, C3).

## Lo que dice el backend
Fuentes: `backend/routes/jornada.js` (marcar, correcciones, revisar, equipo y horas extra), `cuenta.js` (dos pasos y PIN), `actividades.js` y `avisos.js`. Web: `frontend/src/componentes/MiUbicacion.jsx`, `VerUbicacion.jsx`, `ActivarDosPasos.jsx`, `paginas/jornada/Correcciones.jsx`, `RevisarMarcaje.jsx`, `Equipo.jsx` y `Actividades.jsx`.

**Dos pasos desde Perfil (C2)**, en `routes/cuenta.js` (con sesión):
- `POST /cuenta/dos-pasos/iniciar` → `{secreto, enlace}` (`otpauth://…`). Si ya está activa: 400 `YA_ACTIVA`.
- `POST /cuenta/dos-pasos/confirmar` `{codigo}` → `{ok, codigos}` (códigos de respaldo, se muestran una sola vez). Errores 400 `CODIGO_INCORRECTO` («El código no es correcto. Revisa que la hora de tu celular sea automática.») y `YA_ACTIVA`.
- `POST /cuenta/dos-pasos/desactivar` `{contrasena, codigo}` → `{ok}`. Errores 400 `DATOS_INCORRECTOS` («La contraseña o el código no son correctos.») y `NO_ACTIVA`. Quien no tiene contraseña de Control (entra desde Mi AvantCode) desactiva solo con el código.
- Web: `ActivarDosPasos.jsx` (pasos, «Copiar códigos», «Ya los guardé», «Ahora no») y `MiCuenta.jsx` (modal «Desactivar la verificación en dos pasos»). El estado sale de `usuario.dosPasosActivo`.

**Equipo de quien gestiona (D7, paso 5)**, en `routes/jornada.js`. Todos pasan por `gestiona` (`GESTIONAN` = dueno, administrador, rh, supervisor; si no, 403 `SIN_PERMISO` «Esta sección es para quien administra la empresa.»). Un supervisor solo ve su sucursal (`filtroPersonas`).
- `GET /jornada/registros?estado=revision&desde&hasta` → `{desde, hasta, personas, registros}`; cada registro es `formatear(m)` + `persona` (nombre). El rango es de 14 días por omisión y **62 como máximo** (`rango()`); la app pide hoy − 62 días a hoy.
- `POST /jornada/marcajes/:id/revisar` `{decision: validar|rechazar, motivo?}` (motivo ≤ 255) → `{ok, marcaje}`. Errores: 404 `NO_EXISTE`, 409 `NO_EN_REVISION` («Ese registro ya no está en revisión.», también si otra persona lo revisó antes), 403 `PROPIA` («Otra persona debe revisar tus propios registros.», salvo el dueño). Avisa a la persona (`marcaje_revisado`).
- `GET /jornada/correcciones?estado=pendiente` → `{correcciones}` (hasta 200, la más antigua primero); cada una con `persona {id, nombre}` y `original` (`formatear`).
- `POST /jornada/correcciones/:id/resolver` `{decision: aprobar|rechazar, comentario?}` → `{ok}`. Errores: 404 `NO_EXISTE`, 409 `RESUELTA` («Esa corrección ya se resolvió.»), 403 `PROPIA` («Otra persona debe resolver tus propias correcciones.»). Aprobar crea un marcaje `metodo: correccion` y deja el original «corregido».
- `GET /jornada/equipo` → `{fecha, resumen {personas, trabajando, descanso, salieron, sin_entrada, retardos, fuera_de_zona}, personas[]}`; cada persona con `estado` (trabajando · descanso · salio · sin_entrada · sin_salida · descansa), `entrada`, `ultima` (`formatear` con `hora` «HH:mm»), `minutos`, `retardo` y `fuera_de_zona`.
- Avisos de gestión (F5), por `tipo`: `correccion` (enlace `/panel/solicitudes`) y `marcaje_en_revision` (`/panel/entradas-y-salidas`) → Por resolver; `fuera_de_zona` y `ubicacion_simulada` (`/panel/ubicacion`) → Equipo hoy; `horas_extra` (`/panel/solicitudes`) sigue en la web (F3 diferido).
- Web: `Correcciones.jsx` (tarjeta: persona, «pide registrar … el … a las …», «Reemplaza su registro de las …», motivo entre comillas, comentario opcional; «Es tuya: la resuelve otra persona que administre.»), `RevisarMarcaje.jsx` (modal con confirmación y motivo opcional) y `Equipo.jsx` (cifras, filtros y estados `ESTADOS`).

Este alcance **no necesita endpoints nuevos**. F1 usa `/jornada/registros` con la ventana máxima de 62 días (ver Hallazgos).

**Mis actividades (C5, paso 6)**, en `routes/actividades.js` (con sesión y empresa activa):
- `GET /actividades?vista=mias` → `{vista, actividades, personas}`; cada actividad con `id`, `titulo`, `descripcion`, `prioridad` (baja · media · alta · urgente), `estado` (pendiente · en_progreso · en_revision · completada), `fecha_limite` («AAAA-MM-DD» o `null`), `vencida` (la calcula el servidor), `asignado`, `creada_por`, `creada_en`, `completada_en` y `mia`. Orden: `fecha_limite` ascendente (en MySQL las que no tienen fecha van primero). Las completadas hace más de 30 días ya no llegan. Un empleado siempre recibe las suyas aunque no mande `vista`.
- `PATCH /actividades/:id` `{estado}` → `{actividad}`. La persona la avanza hasta «En revisión»; si intenta completarla: 403 `REVISION` («Pásala a «En revisión»: quien te la asignó la da por completada.»). Otros errores: 400 `DATOS_INVALIDOS`, 404 `NO_EXISTE`, 403 `SIN_PERMISO` («Esa actividad no es tuya.»). Pasarla a «En revisión» avisa a quien la creó.
- Web: `Actividades.jsx` (`ESTADOS` con sus insignias, `PRIORIDADES`, `SIGUIENTE` = pendiente → «Empezar», en_progreso → «Enviar a revisión»; vacío «No tienes actividades pendientes» / «Cuando te asignen una, aparece aquí.»). En el inicio de la web solo hay un acceso «Mis actividades».

**Rango libre (C8, paso 6)**: `GET /jornada/mis-registros?desde&hasta`. `rango()` acepta las fechas en cualquier orden y, si hay más de 62 días entre ellas, recorta `desde` (no da error). La app valida antes de pedir: hasta 62 días contando los dos extremos y nada después de hoy.

**Horas esperadas del periodo (guía de UI, paso 6)**: el backend **no las manda** a la persona. Calcularlas en la app no es confiable: dependen del turno asignado en cada fecha (`AsignacionTurno` con `desde` / `hasta`), de los días que aplica el turno (`turnoAplicaEn`) y de los días de descanso obligatorio (`obligatoriosEntre`); la app solo conoce el turno de hoy. Solo existen en el reporte de quien administra (`armarReporte`). Propuesta C12 en `backend-changes/control.md`, pendiente de aprobación; mientras, Registros muestra solo las horas trabajadas.

## Decisiones
| Decisión | Por qué |
|---|---|
| D1 · Mapa: iOS con MapKit (viene en el sistema); Android con **osmdroid** (OpenStreetMap, sin llave). **Decidido por el usuario el 2026-12-15.** La versión va en `gradle/libs.versions.toml` | Sin cuenta ni llave de Google Cloud. |
| D2 · Las barras de pestañas siguen siendo las nativas (sin el dock flotante de vidrio de la web) | Regla de oro: patrones nativos. El lima se usa en la pestaña activa. |
| D3 · Tono «info» violeta de la web (`#5B32D6` sobre `#EFEAFE`) para «Llegó después» y «En curso». **Sí, decidido por el usuario el 2026-12-15** | Igual que la web. |
| D4 · Actividades: tarjeta en Hoy con las pendientes y «Ver todas» (hoja con la lista por estado). **Decidido el 2026-12-15** | Con «Equipo» el admin ya tiene 5 pestañas (el máximo de Apple y Material). Las apps de asistencia ponen las tareas junto a la jornada. |
| D7 · Admin: pestaña «Equipo» con **Por resolver** (F1 + F2 en una sola bandeja con contador), **Equipo hoy** (F4) y el modal **Más en la web** (F6). F5 (avisos que abren estas pantallas) va incluido. F3 (horas extra) queda para después. **Decidido el 2026-12-15** | Son decisiones rápidas de sí o no, o consultas, que tienen sentido en el celular. F3 afecta la nómina y su endpoint calcula el mes entero. |
| D8 · Reloj de Hoy: «Contraste + barra» por omisión (horas en Inter Tight Bold, minutos en Light, los dos puntos tenues y la barra de jornada lima debajo). En Perfil › Apariencia: elegir el estilo entre Contraste, Anillo de segundos y Rodillo, y un interruptor para la barra (encendida por omisión). Se guardan en el equipo (`AjustesReloj` sobre `Preferencias`). **Decidido por el usuario el 2026-12-15** | Referencias: pesos de la pantalla de bloqueo de iOS 26 y Pixel, anillos de temporizadores, rodillo de las apps de flip clock. Sin fuentes nuevas: Inter Tight Light y Bold ya venían empaquetadas. 12/24 h y el tema no son ajustes propios (siguen al sistema). |
| D9 · Presionado en toda la app (el 2026-12-16 el usuario pidió también lima en los botones del diálogo «¿Cerrar sesión?» de Android; `VarianteBoton.Texto`): los **botones** (grandes y chicos, también Fecha, Hora, Enviar, «Marcar todo como leído», «Abrir ajustes» e íconos) se ponen en lima completo con texto negro y escala 0.97; los **enlaces de texto** muestran una pastilla lima suave detrás, sin cambiar de tamaño; las **filas tocables** (avisos, Perfil) se tiñen de lima muy suave, sin escala. Los diálogos del sistema se quedan nativos. **Decidido por el usuario el 2026-12-15** | Antes avisos, corrección de registros y varios botones chicos no respondían al toque o usaban el gris de Material. |
| D10 · Relojes con personalidad: **Carátula gris por omisión** (7 segmentos blancos con los apagados al 7 %, dos puntos lima que parpadean a 1 Hz); nuevos **Matriz lima** (puntos 5×7 con halo), **Flip** (tarjetas que caen al cambiar el minuto) y **Tinta** (papel gris claro, Inter Tight); se **conservan** Contraste, Anillo y Rodillo. Perfil ofrece los siete en ese orden. Dibujados con Canvas / Path, sin fuentes ni dependencias; los mapas de dígitos viven en `shared` (`segmentosDe`, `puntosDe`). Quien ya eligió un estilo lo conserva. **Decidido por el usuario el 2026-12-15** | Vista previa con seis estilos (LCD clásico y VFD descartados). Las librerías encontradas no tenían licencia clara o no servían para SwiftUI; DSEG (OFL) no hizo falta. |
| D5 · Compartir el periodo **como texto** con la hoja de compartir del sistema; PDF y CSV quedan para después. **Decidido por el usuario el 2026-12-16** | Es lo más simple y no necesita backend. En la web solo existe imprimir. |
| D6 · Vidrio (desenfoque) solo en las hojas y la cortina de privacidad; las tarjetas con borde fino y sombra suave, sin desenfoque | El desenfoque en cada tarjeta cuesta rendimiento y contraste en los equipos de gama baja. |
| D11 · De la guía de UI se toma E1 a E6 (paso 7), más E7 a E13 de la revisión en Android. No se toma: oscurecer al presionar (manda D9, lima), «deslizar para marcar», salida en rojo, departamento y jefe directo en Perfil sin revisar el contrato, «Quincena» fija (se ve con el paso 6) ni la entrada escalonada de listas | Deslizar para marcar es más lento y difícil con lector de pantalla; el rojo significa error o rechazo en la app; el periodo depende de cada empresa. Aprobado por el usuario el 2026-12-15. |

## Orden propuesto
1. A1, A2, A4, A5 y A6 (sistema visual), y A3 (destello). Se ve en todas las pantallas desde el inicio.
2. B1 a B5 (distribución) junto con C6 y C4.
3. C2 (dos pasos) y C7 (permisos).
4. C1 y C3 (mapa), cuando se decida D1.
5. D (admin), con las funciones que elija el usuario, más F6.
6. C5 y C8 a C9, según D4 y D5.
7. E1 a E13 (pulido: guía de UI y revisión en Android, D11).

Cada paso: compartido + pruebas → Android → iOS → verificar en las dos (una plataforma a la vez).

## Checklist
### Compartido
- [x] Tokens nuevos (A1), `Tono.NEUTRO` y contadores `marcajesConfirmados` con pruebas (150 pruebas en `testAndroidHostTest`)
- [x] Modelos y API: actividades ✅ (`ActividadesApi`), dos pasos ✅, `geocerca` ✅ y admin ✅ (`EquipoApi`)
- [x] ViewModels: `ActividadesViewModel` ✅, dos pasos ✅, ubicación en vivo ✅, `PorResolverViewModel` y `EquipoHoyViewModel` ✅
- [x] Paso 3 (C2 y C7): `CuentaDosPasosViewModel` con 7 pruebas en `CuentaDosPasosViewModelTest` (éxito, código incorrecto, ya activa, desactivar, contraseña incorrecta), `SesionControl.marcarDosPasos`, `TextosSeguridad.kt` (dos pasos y permisos, `EstadoPermiso`). 182 pruebas en `testAndroidHostTest`
- [x] Paso 2: `cifraTurno`, `textoTurno` con nombre (C6), `notasMarcaje` / `detalleMarcaje` (C4), `lineaEmpresaFecha`, `agruparPorSemana`, `accionAviso` y secciones de Perfil, con pruebas en `DistribucionTest` (156 pruebas en `testAndroidHostTest`)
- [x] Reloj (D8): `AjustesReloj`, `EstiloReloj`, `partesHora` y `progresoJornada` con pruebas en `RelojTest` (166 pruebas en `testAndroidHostTest`)
- [x] Relojes con personalidad (D10): siete estilos (Carátula gris por omisión), `segmentosDe`, `puntosDe`, `PartesHora.digitos` y tokens nuevos en `RelojAC`, con pruebas en `RelojTest` (173 pruebas)
- [x] Paso 4 (C1 y C3): `Geocerca` y `geocerca` en `Marcaje`, `UbicacionMapa.kt` (distancia, dentro o fuera de zona, círculos, `EstadoMiUbicacion`, `AvisoFueraDeZona`, detalle), `TextosUbicacion.kt`, `HoyViewModel.seguirUbicacion` (lee cada 20 s solo con Hoy a la vista) y confirmación antes de marcar fuera de zona; pruebas en `UbicacionMapaTest` y `HoyViewModelTest`. 199 pruebas en `testAndroidHostTest`
- [x] Paso 5 (D7: F1, F2, F4, F5 y F6): paquete `equipo/` (`ModelosEquipo.kt`, `EquipoApi.kt`, `TextosEquipo.kt`), `persona` en `Marcaje` y `Correccion`, `Usuario.gestiona` y `puedeResolverDe`, `PorResolverViewModel` (carga en paralelo, confirmación, motivo o comentario opcional, lo propio no se resuelve salvo el dueño, «ya lo resolvió otra persona» quita y recarga), `EquipoHoyViewModel` (filtros) y `destinoDe` con `tipo` (F5). Pruebas en `PorResolverViewModelTest`, `EquipoHoyViewModelTest` y `TextosEquipoTest`. 219 pruebas en `testAndroidHostTest`
- [x] Paso 6 (C5 y C8): paquete `actividades/` (`ModelosActividades.kt` con `EstadoActividad` y el siguiente paso de la persona, `ActividadesApi.kt`, `TextosActividades.kt`), `ActividadesViewModel` (tarjeta de Hoy con hasta 3 abiertas, por hacer primero; «Ver todas» por estado; no pide al servidor si ya no se puede avanzar; error del servidor tras recargar) y rango libre en `RegistrosViewModel` (`elegirRango`, `errorRango`, `volverAlPeriodo`, `validarRango` y `MAXIMO_DIAS_RANGO`). Pruebas en `ActividadesViewModelTest`, `TextosActividadesTest` y `RangoRegistrosTest`. 232 pruebas en `testAndroidHostTest`
- [x] C9 (D5): `textoCompartirPeriodo` y `RegistrosUi.textoParaCompartir` (rango, resumen y una línea por jornada por semana, sin datos de la persona)
- [x] P27 y P28: `detalleUbicacion(deOtraPersona)` («Distancia a la zona» desde Equipo), `esCorreccionSinUbicacion` y `etiquetaEstadoMarcaje` (sin «En su zona» en correcciones sin ubicación, en el detalle y las listas)
- [ ] Horas esperadas contra trabajadas: C12 aprobado el 2026-12-16; se programa con el despliegue del backend (sale de este subplan)
- [x] Pruebas en `commonTest`: 244 en `testAndroidHostTest` (2026-12-16)
- [x] Paso 7 (E1 a E13): agrupación «Hoy» / «Anteriores» de avisos y formato de fechas (E12) con pruebas; confirmación de salida siempre (E7)
### Android
- [x] Componentes (A2 a A6): compilado (`assembleLocalDebug`); falta verificar en el emulador
- [x] Paso 2 (B1 a B5, C4 y C6): `RelojHoy`, `LineaTiempo`, tarjeta principal, cifras, semanas, acción de avisos y secciones de Perfil. Compilado; falta verlo en el emulador
- [x] Reloj (D8): `RelojHoy` con los tres estilos y `BarraJornada`; Perfil › Apariencia (estilo con opciones y barra con interruptor). Compilado; falta verlo en el emulador
- [x] D10: `jornada/RelojesPersonalidad.kt` (Carátula gris, Matriz lima, Flip y Tinta dibujados con Canvas). Compilado; falta verlo en el emulador
- [x] D9 (presionado): `Enlace`, `BotonIconoAC` y `Modifier.filaPresionable` en `comun/Botones.kt`; sin `TextButton` / `OutlinedButton` / `IconButton` fuera de los diálogos del sistema. Compilado; falta verlo en el emulador
- [x] Paso 3: `DosPasosHoja` (QR, clave, código, respaldo con copiar y compartir; desactivar), fila con estado en Perfil › Seguridad y `PermisosContenido` (ubicación; Android no pide cámara). Compilado; falta verlo en el emulador
- [ ] Pantallas (resto de C), y D según la elección
- [x] Paso 4: `MapaUbicacion.kt` (osmdroid 6.1.20, solo vista, atribución), tarjeta «Lugar» con mapa y aviso en Hoy, diálogo «¿Marcar fuera de tu zona?», `HojaDetalleMarcaje` desde Hoy y Registros con «Abrir en Mapas». Verificado en el emulador el 2026-12-15
- [x] Paso 5: pestaña «Equipo» (ícono `ic_equipo`, insignia con los pendientes) solo para quien gestiona; `equipo/EquipoContenido.kt` con segmentos, Por resolver (tarjetas, diálogo para validar y aprobar, hoja para rechazar), Equipo hoy (cifras, filtros, personas, se recarga cada minuto) y hoja «Más en la web»; avisos de gestión abren la pestaña (F5). Verificado en el emulador el 2026-12-15 con admin y empleado1
- [x] Paso 6: `actividades/ActividadesTarjeta.kt` (tarjeta en Hoy, solo si tiene actividades; botón a todo el ancho; hojas «Ver todas» y detalle) y en Registros el periodo abre una hoja con `DateRangePicker` de Material 3 (hasta hoy y un año atrás; botones fijos abajo con el error junto a ellos) y «Últimos 14 días». Verificado en el emulador el 2026-12-15 con empleado1
- [x] Paso 7: E2 a E13 (E1 ya existía). Compilado y verificado en el emulador: Hoy, Registros, Avisos (deslizar) y Perfil (cerrar sesión, cancelar). Los esqueletos (E3) compilan pero no se vieron en pantalla (la carga es muy corta)
- [x] Cierre (2026-12-16): «Compartir el periodo» (hoja del sistema con el texto), corrección sin «En su zona» en lista y detalle, botones del diálogo «¿Cerrar sesión?» en lima (`VarianteBoton.Texto`; «Cerrar sesión» en rojo en reposo). Verificado en el emulador con empleado1
- [x] Verificado con mobile-mcp y `adb` (pasos 1 a 7). TalkBack en contraseña y PIN queda como prueba manual del usuario en `docs/ESTADO.md`
### iOS
- [x] Componentes (A2 a A6): compilado («Control Local»); falta verificar en el simulador
- [x] Paso 2 (B1 a B5, C4 y C6): `RelojHoy.swift`, `LineaTiempo.swift`, tarjeta principal, cifras, semanas, acción de avisos y secciones de Perfil. Compilado («Control Local»); falta verlo en el simulador
- [x] Reloj (D8): `RelojHoy.swift` (`RelojHoyAjustado` observa el ajuste), tres estilos y `BarraJornada`; Perfil › Apariencia (`Picker` y `Toggle`). Compilado («Control Local»); falta verlo en el simulador
- [x] D10: `Jornada/RelojesPersonalidad.swift` (Carátula gris, Matriz lima, Flip y Tinta con Canvas) y `ColoresReloj` / `MedidasReloj` en `Tema.swift`. Compilado («Control Local»); falta verlo en el simulador
- [x] D9 (presionado): `EstiloEnlaceAC`, `EstiloFilaAC` y la variante `.icono` en `EstiloBoton.swift`; `BotonTexto` y `EnlacesLegales` como enlace; filas de Avisos y Perfil; flechas, lápiz y «Pedir corrección»; «Marcar todo como leído» y «Abrir ajustes» con el estilo; «Enviar» de la corrección fijo abajo. Compilado («Control Local»); falta verlo en el simulador
- [x] Paso 3: `DosPasosCuentaView` (QR, `ShareLink`, `UIPasteboard`), fila en Perfil › Seguridad y `PermisosView` (ubicación y cámara, se relee al volver a la app). Compilado («Control Local»); falta verlo en el simulador
- [ ] Pantallas (resto de C), y D según la elección
- [x] Paso 4: `MapaUbicacion.swift` (MapKit), tarjeta «Lugar» con mapa, alerta fuera de zona, `HojaDetalleMarcaje` desde Hoy y Registros. Compilado («Control Local»); verificado en el simulador el 2026-12-16 con empleado1 (mapa en Hoy, detalle con y sin ubicación)
- [x] Paso 5: `Equipo/EquipoView.swift` (`PantallaOpcional`, `Picker` segmentado, Por resolver con `.alert` y hoja de rechazo, Equipo hoy con `Grid`, filtros y filas, hoja «Más en la web») y pestaña en `InicioView` solo para quien gestiona, con insignia y rutas de F5. Compilado («Control Local»); verificado en el simulador el 2026-12-16 con admin (Por resolver y Equipo hoy; diálogos de validar y rechazar cancelados, sin aprobar nada). «Ver ubicación» sube a 44 pt.
- [x] Paso 6: `Actividades/ActividadesTarjeta.swift` (tarjeta, «Ver todas» y detalle en hojas) en `HoyView` (jalar para recargar también recarga actividades) y en `RegistrosView` el periodo abre `HojaRango` (dos `DatePicker` nativos, botón fijo abajo) y «Últimos 14 días». `xcodegen` por la carpeta nueva. Compilado («Control Local») sin advertencias; verificado en el simulador el 2026-12-16 (tarjeta, «Ver todas», detalle, una actividad pasó de Pendiente a En progreso; rango 1–30 nov funciona y 107 días muestra el error, que ahora va sobre el botón fijo para no quedar tapado)
- [x] Paso 7 (E1, E3 a E13): `.sensoryFeedback` en Hoy y kiosco (E1); `Comun/Esqueleto.swift` (`EsqueletoLista`, brillo con `Opacidad.esqueleto`, `Opacidad.brilloEsqueleto` y `Movimiento.brilloEsqueleto`, sin animar con «Reducir movimiento») en Hoy, Registros, Equipo y Avisos (E3); Avisos pasó a `List` con `swipeActions` y acción de VoiceOver «Marcar como leído» (E4), grupos Hoy / Anteriores (E5) y `vm.texto(aviso, de24)` (E12); banner `BannerUbicacion` en Hoy con `PermisoUbicacion.negado` (E6); cerrar sesión siempre confirma (E7); chevrons (E9), Tinta (E8), «Pedir corrección» y nota del marcaje a todo el ancho (E10, E11) y cifras de igual altura (E13). Compilado y verificado en el simulador el 2026-12-16; los esqueletos se vieron en Hoy, la vibración no se puede ver en el simulador
- [x] Compila («Control Local», `xcodebuild`, 2026-12-16)
- [x] Verificado en el simulador (pasos 4 a 7, 2026-12-16; capturas con `simctl` porque mobile-mcp se atrasaba)
- [x] Cierre (2026-12-16): «Compartir el periodo» con `ShareLink` (texto copiado y revisado) y detalle desde Equipo con «Distancia a la zona». Verificado en el simulador con admin
- [x] XCUITest: `FlujoEmpresaDemoUITests` 4/4 contra el backend real (2026-12-16; en el cierre `testDosPasosConCodigoReal` pasó al tercer intento, ver hallazgos)

## Pendientes (bloqueados)
| Qué | Espera |
|---|---|
| Push para el admin | P10 + C5 (externo) |
| Horas esperadas contra trabajadas con barra en Registros (paso 6) | C12 aprobado; se programa con el despliegue del backend (`docs/ESTADO.md`) |

## Hallazgos
- Los mosaicos de `tile.openstreetmap.org` tienen una política de uso que no permite cargas grandes desde apps. Sirven para desarrollo y pruebas; **antes de producción hay que elegir proveedor de mosaicos para Android** (decisión del usuario). iOS usa MapKit y no tiene este problema.
- Las correcciones aprobadas no guardan ubicación: la hoja muestra «Este registro no guardó ubicación», pero el backend manda «Corrección aprobada» como lugar y «En su zona» como estado. Resuelto (P28, 2026-12-16): una corrección sin ubicación ya no muestra estado de zona ni distancia.
- «Por resolver» pide los marcajes «en revisión» de los últimos 62 días, el máximo que acepta `GET /jornada/registros`. Uno más antiguo sin revisar no aparece en la app (sí en la web, eligiendo el rango). No bloquea: los marcajes sin conexión llegan en horas o días. Si hiciera falta, se propondría en `backend-changes/control.md` un `estado=revision` sin rango.
- La hoja de detalle (paso 4) dice «Distancia a tu zona» y «Estás…»: al abrirla quien administra desde Equipo, el texto habla en segunda persona aunque el marcaje es de otra persona. Resuelto (P27, 2026-12-16): desde Equipo dice «Distancia a la zona».
- `BotonAC` de Android ya tenía la escala 0.97 al presionar (E2), confirmado en el paso 7.
- Android: los botones del diálogo «¿Cerrar sesión?» son `TextButton` de Material (diálogo del sistema), así que no se ponen en lima al presionar como el resto (D9). Resuelto el 2026-12-16 a pedido del usuario: ahora usan `BotonAC` con `VarianteBoton.Texto`. Ese mismo día el usuario pidió lo mismo en el diálogo de validar o aprobar de Equipo y en los selectores de fecha y hora (hecho y verificado en el emulador). Después, también el diálogo «¿Marcar fuera de tu zona?» de Hoy y el de salir del kiosco, y el reloj del selector de hora pasó del lila de Material a los colores de la marca (`coloresReloj()`). Ya no queda ningún `TextButton` en la app.
- Esqueletos (E3): la carga contra el backend local es tan corta que solo se vieron en Hoy de iOS. Verlos en una red lenta queda para la beta.
- Actividades en Hoy (D4): si la persona no tiene ninguna, la tarjeta no aparece (la web muestra un vacío, pero en su página propia; en Hoy sería ruido). Si solo tiene completadas, la tarjeta dice «No tienes actividades pendientes» con «Ver todas». Orden en la tarjeta: primero las que tiene que hacer y con fecha más próxima, luego las sin fecha y al final las «en revisión».
- El selector de rango de Android sale en el idioma del teléfono (el emulador está en inglés), como el de la corrección.
- `testDosPasosConCodigoReal` es inestable si el simulador va lento: el código se genera antes de escribirlo (la escritura tardó ~14 s) y puede caducar, o el envío automático se adelanta al toque de «Verificar». No depende de la app; pasó al tercer intento el 2026-12-16.
- La siembra (`sembrar-empresa.js`) crea 3 actividades para Empleado Uno (una con fecha futura, una vencida y una en revisión). En la base local actual se crearon igual con la API; durante la verificación en Android empleado1 empezó y envió a revisión «Revisar precios de la promoción».
- En iOS, `BotonPrincipal` y `BotonMarcar` pintan el fondo fuera del `Button`, por eso el fondo no responde al toque (se arregla en A2).

## Registro
- **2026-12-15** · Plan escrito con los cuatro análisis (empleado y kiosco, admin, diseño y referencias). El usuario decide D1 (osmdroid), D3 (violeta), D4 (actividades en Hoy) y D7 (admin: Por resolver, Equipo hoy y Más en la web). Empieza el paso 1 (sistema visual).
- **2026-12-15** · Paso 1 (sistema visual A1 a A6) programado y compilado en las dos plataformas: tokens, `BotonAC` / `EstiloBotonAC` (presionado lima), `ConDestello`, insignias, `Cifra`, tarjeta con sombra, entrada y paridad. Falta verificarlo a la vista en emulador y simulador (una plataforma a la vez).
- **2026-12-15** · Paso 2 (B1 a B5, C4 y C6) programado y compilado en las dos plataformas. Hoy: encabezado con la empresa, tarjeta principal (reloj, estado y botones), «Tu lugar», cifras «Tiempo hoy» y «Mi turno» (nombre del turno), y línea de tiempo con notas (GPS falso, validado, sin conexión con la hora en que llegó). Registros: semanas y correcciones al final. Avisos: acción visible. Perfil: Cuenta, Seguridad y Legal, y cerrar sesión al final. El kiosco ya tenía la jerarquía de la web y no cambió. El reloj quedó aparte (`RelojHoy`) para el estilo que elija el usuario. Falta verlo en el emulador y el simulador, y correr los XCUITest.
- **2026-12-15** · Reloj de Hoy (D8) programado y compilado en las dos plataformas: «Contraste + barra» por omisión, «Anillo de segundos» y «Rodillo», barra de jornada calculada con el turno (cruza la medianoche, se topa al 100 % pero el texto dice lo real) y Perfil › Apariencia para elegir estilo y barra. Una sola etiqueta para el lector de pantalla; con «reducir movimiento» nada se anima. Los dos puntos van en negro al 30 %: el lima no se lee sobre la tarjeta clara. Falta verlo en el emulador y el simulador.
- **2026-12-15** · D9 (presionado en toda la app) y paso 3 (C2 y C7) programados y compilados en las dos plataformas. Botones en lima completo, enlaces con pastilla lima suave y filas con lima muy suave; los diálogos del sistema siguen nativos. Dos pasos desde Perfil › Seguridad sin endpoints nuevos (activar con QR y códigos de respaldo; desactivar con contraseña y código). Permisos en Perfil: ubicación (y cámara en iOS) con «Abrir ajustes». En iOS, «Enviar» de la corrección pasó de la barra a un botón fijo abajo y «Marcar todo como leído» de la barra al contenido. 182 pruebas en `testAndroidHostTest`. Falta verlo en el emulador y el simulador, y correr los XCUITest.
- **2026-12-15** · Relojes con personalidad (D10) programados y compilados en las dos plataformas: Carátula gris por omisión, Matriz lima, Flip y Tinta, dibujados con Canvas / Path sin fuentes nuevas, más Contraste, Anillo y Rodillo. Los dos puntos van en lima en todos; en Carátula y Matriz parpadean una vez por segundo (fijos con «reducir movimiento»), y el Flip no cae con esa opción. 173 pruebas en `testAndroidHostTest`. Falta verlo en el emulador y el simulador, y correr los XCUITest.
- **2026-12-15** · Se revisó con el usuario una guía de UI para apps de control de tiempos. Se agrega el paso 7 (E1 a E6: vibración en iOS, escala al presionar en Android, esqueletos, deslizar avisos, avisos por «Hoy» / «Anteriores» y banner de permiso de ubicación) y la decisión D11 con lo que no se toma.
- **2026-12-15** · Revisión en el emulador Android de los pasos 1 a 3 y los relojes: todo funciona y se ve como en iOS. Los detalles encontrados se agregan al paso 7 como E7 a E13 (confirmar cierre de sesión, contraste de Tinta, flechas en Perfil, botón de corrección, notas de marcaje, fechas de avisos y altura de cifras).
- **2026-12-15** · Paso 4 (C1 y C3) programado y compilado en las dos plataformas, sin endpoints nuevos. Hoy: mapa en la tarjeta «Lugar» con mi punto, la geocerca y la precisión, aviso dentro o fuera de zona y confirmación antes de marcar fuera. Detalle del marcaje en hoja con mapa, distancia, radio, coordenadas y precisión, notas y «Abrir en Mapas». Verificado en el emulador Android (dentro de zona, a 397 m con el aviso y el diálogo, detalle con y sin ubicación). Falta verlo en el simulador iOS. 199 pruebas en `testAndroidHostTest`.
- **2026-12-15** · Paso 5 (D7) programado: pestaña «Equipo» solo para dueño, administrador, RH y supervisor, con «Por resolver» (registros sin conexión y correcciones: validar, aprobar o rechazar con motivo o comentario opcional), «Equipo hoy» (cifras, filtros y personas, con su última ubicación en la hoja de detalle) y «Más en la web». Los avisos de corrección y de registro sin conexión abren Por resolver; los de fuera de zona y GPS falso, Equipo hoy (F5). Sin endpoints nuevos. 219 pruebas. Verificado en el emulador (admin ve 5 pestañas con «1 por resolver»; empleado1, 4). iOS compila; falta verlo en el simulador. F3 (horas extra) y el push para el admin siguen fuera.
- **2026-12-15** · Paso 6 programado. C5: tarjeta «Mis actividades» en Hoy (D4) con «Empezar» y «Enviar a revisión», «Ver todas» y detalle en hojas. C8: rango libre en Registros (hasta 62 días, validado en la app) con `DateRangePicker` en Android y dos `DatePicker` en iOS. Horas esperadas: el backend no las da y no se pueden calcular bien en la app; propuesta C12 en `backend-changes/control.md`, pendiente. C9 espera D5. 232 pruebas. Verificado en el emulador Android; iOS compila, falta el simulador.
- **2026-12-16** · Paso 7 en Android y compartido cerrado: se compiló lo del agente anterior; E4 (deslizar un aviso no leído a la izquierda lo marca leído, la fila vuelve a su lugar y tiene la acción «Marcar como leído» para el lector de pantalla), E2, E3 (`EsqueletoLista` en Hoy, Registros, Equipo y Avisos), E8, E10, E11 y E13 revisados. 241 pruebas sin fallos. Verificado en el emulador. Falta iOS.
- **2026-12-16** · Paso 7 en iOS hecho y pasos 4 a 7 verificados en el simulador (empleado1 y admin). E1, E3 a E13 programados; Avisos ahora es una `List` para poder deslizar. Defectos corregidos: el error del rango de Registros quedaba tapado por el botón fijo; «Listo» de actividades y «Ver ubicación» de Equipo medían menos de 44 pt. Sin cambios en código compartido; pruebas sin fallos. Pendientes del usuario sin tocar: «Distancia a tu zona» para el admin y ocultar «En su zona» en correcciones sin ubicación. Nota: mobile-mcp muestra capturas y árbol atrasados en este simulador; se verificó con `simctl io screenshot`.
- **2026-12-16** · Cierre de la sesión: `testAndroidHostTest` 241 + 9 de `core` sin fallos, `assembleLocalDebug` OK y `FlujoEmpresaDemoUITests` 4/4. Pasos 1 a 7 hechos; quedan C9 (D5), C12 y las decisiones P27–P29 de ESTADO.
- **2026-12-16** · Decisiones del usuario aplicadas y subplan cerrado. P27: el detalle abierto desde Equipo dice «Distancia a la zona». P28: las correcciones sin ubicación no dicen «En su zona» (detalle y listas). D5/C9: «Compartir el periodo» como texto en Registros. Lima en los botones del diálogo «¿Cerrar sesión?» de Android. C12 aprobado para programarse con el despliegue; P29 queda para antes de publicar. 244 pruebas, `assembleLocalDebug` OK, verificado en el emulador y el simulador, `FlujoEmpresaDemoUITests` 4/4 (`testDosPasosConCodigoReal` al tercer intento por lentitud del simulador).
- **2026-12-16** · A pedido del usuario, lima al presionar en todos los diálogos de Android (validar o aprobar de Equipo, selectores de fecha y hora, «¿Marcar fuera de tu zona?» y salir del kiosco) con `VarianteBoton.Texto`, y el selector de hora con los colores de la marca (`coloresReloj()`). Ya no queda `TextButton`. `assembleLocalDebug` OK; verificado en el emulador salvo el diálogo del kiosco (no se activó el modo kiosco).
