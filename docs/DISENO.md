# Diseño · tokens y UI nativa

## Regla de oro
La web es la referencia de **negocio e identidad visual**, no de layout. No se calcan layouts de escritorio ni tablas densas: cada flujo se traduce a patrones nativos de iOS (SwiftUI) y Android (Material 3).

## Fuente única de tokens
```
web: --ac-* en sistema.css  ──(a mano, con /tokens-web)──►  core:designsystem/Tokens.kt
                                                              ├─► Android: apps/*/androidApp/.../tema/TemaAC.kt (MaterialTheme)
                                                              └─► iOS:     apps/*/iosApp/.../Comun/Tema.swift (Color.ac*, Opacidad, Espacio, Radio, Altura)
```
- **`Tokens.kt` es la única fuente** en las apps (`ColoresAC`, `OpacidadesAC`, `EspaciadoAC`, `RadiosAC`, `AlturasAC`, `TipografiaAC`). No se crea un `tokens.json` ni otro archivo paralelo: duplicaría la fuente.
- Las pantallas no llevan colores, espacios ni radios sueltos: siempre desde el tema.
- **Colores de estado** (P11, 2026-12-11: las apps siguen a la web, `control.css`): `exito` #0b655d sobre `exitoFondo` #e6f5f2 (`.ctl-ok`), `error` #b42318 sobre `errorFondo` #fdecea (`.ctl-aviso`) y `aviso` #8a5a00 sobre `avisoFondo` #fff6e0 (`.ctl-aviso--suave`). El mismo color sirve de texto, indicador y borde. Contraste AA: 6,2:1 · 5,8:1 · 5,5:1 sobre su fondo, y 6,9 · 6,6 · 5,9 sobre blanco. Ya no hay `*Texto` ni `OpacidadesAC.fondo*`.
- **Radios** (escala de la web): `chico` 12 (campos, avisos, teclas), `medio` 20, `grande` 24 (tarjetas y panel, como `.card`), `extra` 32, `pastilla` 999 (botones y etiquetas). Lo que antes era `medio` 12 pasó a `chico`; lo que era `grande` 20 pasó a `grande` 24.
- **Alturas** (`AlturasAC`): `boton` 52 (botón estándar), `botonGrande` 64 (teclado y acciones del kiosco), `tactilIos` 44 y `tactilAndroid` 48 (mínimo de filas e íconos). En iOS: `Altura.boton`, `.botonGrande`, `.tactil`.
- **Tema claro:** solo en la beta. Android: `lightColorScheme`, tema XML `Theme.Material.Light` y barras con `SystemBarStyle.light`. iOS: `UIUserInterfaceStyle = Light` en `project.yml` y `.preferredColorScheme(.light)` (el panel oscuro del inicio de sesión usa `.dark`).

## Sistema visual de SP-06B (A1 a A6, 2026-12-15)
Tokens en `Tokens.kt`; Android los expone en `TemaAC.kt` y iOS en `Tema.swift`.
- **Movimiento** (`MovimientoAC` → `CurvaAC`/`tweenAC()` · `Movimiento.curva()`): curva `--ac-ease` `cubic-bezier(.22,.61,.36,1)`; duraciones rápida 120, normal 200, hoja 350, entrada 300 ms; escala al presionar 0.97. Todo respeta «reducir movimiento» (iOS `accessibilityReduceMotion`; Android, escala de animaciones en 0, `movimientoReducido()`).
- **Insignias** (`InsigniasAC`): éxito `#E4F4EF`/`#0B655D`, aviso `#FFF1D2`/`#8A5A00`, error `#FDE8E7`/`#B3261E`, info violeta `#EFEAFE`/`#5B32D6`, neutra negro al 6 % con `#464646`. Son distintas de los colores de mensaje (`exito`/`aviso`/`error`). `Tono` tiene ahora `INFO` (violeta: «En curso», «Llegó después») y `NEUTRO` (registrado, corregido, avisos informativos).
- **Otros tokens:** `OpacidadesAC.limaNoLeido` .20, `textoOscuroSecundario` .62, `textoOscuroTerciario` .36; `RadiosAC.campo` 14 y `hoja` 28; `SombrasAC` (borde `rgba(20,20,20,.045)` y dos capas de sombra; sin «spread» negativo en Compose ni SwiftUI, así que la capa larga se aproxima con menos desenfoque y opacidad).
- **Botón presionado en lima (A2):** al presionar, fondo `#D4FF3F`, texto `#161616`, escala 0.97 con resorte; regresa en ~200 ms. Sin ripple. Deshabilitado con `OpacidadesAC.deshabilitado` (un botón `cargando` no se atenúa). Android: `BotonAC` (`comun/Botones.kt`, variantes `Principal`, `Secundario`, `Tenue`). iOS: `EstiloBotonAC` (`Comun/EstiloBoton.swift`); el fondo va dentro del estilo, nunca fuera del `Button`. Los `TextButton` / `BotonTexto` no cambian.
- **Destello al marcar (A3):** `ConDestello` (`comun/Destello.kt` · `Comun/Destello.swift`): check animado (~420 ms) y 10 chispas lima (< 600 ms) desde el centro; no bloquea ni se repite; con «reducir movimiento», solo el check fijo. Se dispara con `HoyUi.marcajesConfirmados` / `KioscoUi.marcajesConfirmados` (suben solo con marcajes confirmados por el servidor). La háptica de éxito sigue donde estaba.
- **Componentes (A4):** `Etiqueta` = insignia con punto de 6; `Tarjeta` con radio 24, borde y sombra suave (`sombraTarjeta()` / `.tarjetaAC()`); `Cifra` (13 gris, 28 SemiBold tabular, detalle 12.5); `Vacio`; avisos no leídos con lima al 20 %; insignia de pestaña negra con texto blanco; pestaña activa con indicador lima (en iOS, `AparienciaBarras`: ícono y título en negro con `selectionIndicatorImage` lima; el lima no se lee como texto).
- **Entrada (A5):** `entradaPantalla()` en las pantallas de pestaña: fundido y 10 dp/pt en 300 ms, solo la primera vez.
- **Paridad (A6):** etiquetas a 14 (`Font.acEtiqueta()` en iOS), `Envuelto` (Layout) para las etiquetas de jornada, borde negro del campo al enfocar en iOS, reloj de Hoy SemiBold con tracking -0.04 em.

**Estilos de la web (referencia):**
| App | Archivos |
|---|---|
| Control | `../../web/avantcode-control/frontend/src/estilos/sistema.css` (variables `--ac-*`), `control.css`, `tailwind.config.js` |
| Academy | `../../web/avantcode-academy/frontend/src/index.css`, `src/styles/` |

## Reloj de Hoy (D8, 2026-12-15)
- Componente aparte: Android `jornada/RelojHoy.kt`, iOS `Jornada/RelojHoy.swift` (`RelojHoyAjustado` observa `HoyViewModel.reloj`). Lógica en `shared/jornada/Reloj.kt`: `partesHora`, `progresoJornada`, `EstiloReloj`, `AjustesReloj` (se guarda en `Preferencias`, una instancia `single` en Koin).
- Medidas en `RelojAC` (`Tokens.kt`): hora 56 con tope 84 (crece con Dynamic Type / escala de fuente), anillo de 176 con trazo 3 y punta 9, barra de 4, rodillo 180 ms, separador al 30 % y pista al 8 %.
- **Contraste**: horas Inter Tight Bold, minutos Light, mismo tamaño, números tabulares, tracking -0.04 em. Los dos puntos van en **lima** (decisión del usuario, 2026-12-15, aunque contrastan poco sobre la tarjeta clara). a. m./p. m. pequeño solo con 12 h.
- **Anillo de segundos**: hora SemiBold dentro de un anillo lima con pista tenue; avanza a saltos de un segundo (no se anima el barrido). Punta negra con centro lima para que se vea en claro. Decorativo para el lector.
- **Rodillo**: el dígito que cambia sube con fundido (iOS `contentTransition(.numericText())`, Android `AnimatedContent` por dígito). Solo anima al cambiar el minuto.
- **Barra de jornada**: lima sobre pista tenue, con «3 h 20 min de 9 h» debajo y valor accesible «41 % de la jornada…». No se muestra sin turno, en descanso o si no registra jornada.
- Accesibilidad: una sola etiqueta «Hora: 9:41 a. m.» (sin anuncios cada minuto). Con «reducir movimiento» nada se anima.
- Perfil › Apariencia (solo si registra jornada): estilo del reloj y barra de jornada.

### Relojes con personalidad (D10, 2026-12-15)
- **Por omisión: Carátula gris.** En Perfil, siete estilos en este orden: Carátula gris, Matriz lima, Flip, Tinta, Contraste, Anillo y Rodillo. Quien ya había elegido uno lo conserva.
- Se dibujan con Canvas / Path, **sin fuentes nuevas**: Android `jornada/RelojesPersonalidad.kt`, iOS `Jornada/RelojesPersonalidad.swift`. Los mapas de los dígitos vienen de `shared` (`segmentosDe`, `puntosDe`, `PartesHora.digitos`), así las dos plataformas dibujan lo mismo. Con 12 h y una hora de una cifra, el primer dígito queda apagado (en Flip se omite la tarjeta).
- **Carátula gris**: carátula `#2E2E2E` → `#1F1F1F`, radio 20, trazo interior blanco al 8 %, sombra interior abajo y reflejo diagonal (blanco 5 % → 0). Dígitos de 7 segmentos blancos inclinados 6°, apagados al 7 %. a. m./p. m. en blanco al 60 %.
- **Matriz lima**: carátula `#161616`, puntos 5×7 lima con halo barato (círculo tenue detrás, sin desenfoque) y apagados al 8 %.
- **Flip**: tarjetas `#1E1E1E` / `#232323`, radio 10, bisagra negra, dígitos `#F7F7F7` en Inter Tight Bold; al cambiar el minuto cae la mitad de arriba del dígito anterior (450 ms, solo los que cambian).
- **Tinta**: papel `#E9E8E2` con borde fino, horas Bold y minutos Light, regla al 15 % y «HORA DE LA SUCURSAL».
- Los dos puntos van en **lima** en todos. En Carátula y Matriz parpadean: un cambio por segundo (segundo par encendido, impar al 15 %), en su propia capa para no redibujar los dígitos. Con «reducir movimiento», fijos y sin caída del Flip.
- Medidas y colores en `RelojAC` (`Tokens.kt`), expuestos en iOS como `ColoresReloj` / `MedidasReloj` (`Tema.swift`).

## Presionado (D9, 2026-12-15)
Todo lo que se toca responde, con tres intensidades de lima:
| Elemento | Al presionar | Android | iOS |
|---|---|---|---|
| Botón (principal, secundario, chico, ícono) | Fondo lima `#D4FF3F` completo, texto negro, escala 0.97 con resorte | `BotonAC` (variantes), `BotonIconoAC` | `EstiloBotonAC` (`.principal`, `.secundario`, `.tenue`, `.icono`) |
| Enlace de texto | Pastilla lima suave detrás (`limaPresionado`, 0.45), texto negro, sin escala ni cambio de tamaño | `Enlace` (lo usan `BotonTexto` y `EnlacesLegales`) | `EstiloEnlaceAC` |
| Fila de lista | Fondo lima muy suave (`limaPresionado`), sin escala | `Modifier.filaPresionable` | `EstiloFilaAC` |

- Con «reducir movimiento» no hay escala; el color sí cambia.
- Área táctil mínima: 48 dp / 44 pt también en los botones compactos e íconos.
- Los diálogos del sistema (`AlertDialog`, selectores de fecha y hora, `.alert`, `confirmationDialog`) se quedan nativos. Excepción en Android: los botones de todos los diálogos de la app («¿Cerrar sesión?», «¿Marcar fuera de tu zona?», salir del kiosco, validar o aprobar de Equipo y los selectores de fecha y hora) usan `BotonAC` con `VarianteBoton.Texto` (sin fondo ni borde; lima al presionar), y el selector de hora usa los colores de la marca (`coloresReloj()`: lo elegido en lima con texto negro, el resto gris). Decidido por el usuario el 2026-12-16. No uses `TextButton`.
- No uses `TextButton`, `OutlinedButton`, `IconButton` ni `.buttonStyle(.plain)` / `.bordered` en pantallas propias.

## Pulido del paso 7 (E2 a E4, 2026-12-16)
- **Escala al presionar (E2):** `BotonAC` y `BotonIconoAC` escalan a `MovimientoAC.escalaPresionado` (0.97) con resorte; el fondo sigue en lima (D9). Sin escala con «reducir movimiento». Las filas de lista no escalan.
- **Esqueletos (E3):** `EsqueletoLista(descripcion, filas)` (`comun/Esqueleto.kt`) en lugar del indicador que gira al cargar listas; bloques `OpacidadesAC.esqueleto` y franja `brilloEsqueleto` (1.2 s). Sin brillo con «reducir movimiento». Lo anuncia el lector de pantalla con el texto de «cargando».
- **Deslizar un aviso (E4):** hacia la izquierda marca leído; la fila vuelve a su lugar (no sale de la lista). Alternativa accesible: acción personalizada «Marcar como leído». Solo en no leídos.

## Mapa (C1 y C3, 2026-12-15)
- Tokens en `MapaAC`: geocerca en negro (`geocerca`, trazo 2 con relleno al 10 %), precisión y mi punto en azul (`precision`, `puntoYo`), punto del marcaje según su estado (`puntoValidado`, `puntoFuera` rojo, `puntoNeutro`), con borde blanco.
- Alto: 180 en la tarjeta «Lugar» de Hoy y 240 en la hoja de detalle. El mapa no se mueve con el dedo: es para ver, no para explorar («Abrir en Mapas» lleva a la app de mapas).
- Android usa osmdroid (D1) con los mosaicos de OpenStreetMap y su atribución visible; iOS usa MapKit (`Map`, `MapCircle`, `Annotation`).
- Para el lector de pantalla el mapa es un solo elemento con una etiqueta que dice la distancia y si está dentro de la zona (textos en `TextosUbicacion.kt`).

## Pestaña Equipo (D7, 2026-12-15)
- Solo para quien gestiona la jornada (dueño, administrador, RH, supervisor), entre Registros y Avisos, con insignia negra de pendientes como Avisos.
- Arriba, dos segmentos: «Por resolver · n» y «Equipo hoy». En Android el elegido va con fondo lima (como el indicador de la barra); en iOS, `Picker` segmentado nativo. «Más en la web» es un enlace (Android) o botón de la barra (iOS) que abre una hoja.
- Cada pendiente es una tarjeta: persona, qué y cuándo, insignias («Sin conexión», «GPS falso» en rojo) y «Rechazar» (secundario) + «Validar» / «Aprobar» (principal) 50/50. Validar y aprobar se confirman con el diálogo nativo; rechazar abre una hoja con el motivo opcional y los botones fijos abajo. Lo propio se muestra sin botones, con la nota de la web.
- Equipo hoy: cuatro cifras en 2×2, filtros en pastillas con scroll horizontal (elegido en negro) y una tarjeta con las personas; tocar una con ubicación abre la hoja de detalle del paso 4. Sin tokens nuevos.

## Mis actividades y rango de Registros (C5 y C8, 2026-12-15)
- «Mis actividades» es una tarjeta en Hoy, después de las cifras y antes de «Tus registros de hoy», solo si la persona tiene actividades. Encabezado con el resumen («2 por hacer · 1 en revisión») y el enlace «Ver todas». Hasta 3 filas: título, insignias de estado y prioridad (tonos de la web), fecha límite (ámbar en negrita si venció) y el botón secundario «Empezar» / «Enviar a revisión» a todo el ancho. Tocar la fila abre el detalle en hoja. «Ver todas» abre una hoja con los estados como encabezados y una tarjeta por estado.
- En Registros, el periodo («2 dic – 15 dic» con ícono de calendario) se toca para elegir fechas: Android, `DateRangePicker` de Material 3 en hoja con «Cancelar» y «Ver estas fechas» fijos abajo y el error junto a ellos; iOS, dos `DatePicker` en un `Form` con el botón principal fijo abajo. Con un rango elegido aparece el enlace «Últimos 14 días». Sin tokens nuevos.

## Brechas conocidas (revisar con `/tokens-web`)
| Tema | Web | Apps | Qué hacer |
|---|---|---|---|
| Radios | `--ac-radio-sm` 12 · `--ac-radio` 20 · `--ac-radio-lg` 24 · `--ac-radio-xl` 32 (Academy `sitio.css`: 28 y 40) | ✅ Escala de la web (2026-12-11): `chico` 12 · `medio` 20 · `grande` 24 · `extra` 32 | — |
| Tipografía | Inter (texto) / Inter Tight (títulos) + `--ac-track-*` (solo en `estilos/demo/panel.css`; el resto son `em` sueltos) | ✅ Empaquetadas (2026-12-06): títulos en Inter Tight con tracking negativo, texto en Inter (`TemaAC.kt` / `Font.ac`) | — |
| Movimiento | `--ac-ease` y duraciones de .2s / .3s | ✅ `MovimientoAC` (2026-12-15) | — |
| Colores de estado | `control.css`: #b42318 / #0b655d / #8a5a00 sobre fondos claros | ✅ Los de la web (2026-12-11): `exito` / `error` / `aviso` + `*Fondo` | — |
| Acentos | tailwind `teal` (50/500/700) y `violeta` | Sin token | Decidir si entran (P11) |
| Altura de botón | — | ✅ `AlturasAC` (2026-12-11): `boton` 52, `botonGrande` 64, mínimos táctiles 44 / 48 | — |
| Modo oscuro | La web no tiene | ✅ Solo claro en la beta (2026-12-11), forzado en las dos apps | Paleta oscura: decisión de producto posterior |

## Marca
- Como `Layout/Marca.jsx` del sistema interno: logo circular + «ΛVΛNT» (peso 600) + producto (peso 300), junto, en Inter Tight con 0.08 em. Constantes en `core:designsystem/Marca.kt` (`MarcaAC`); el producto («CONTROL», «ACADEMY») va en los textos de cada app.
- Componente `Marca(claro:)` en cada plataforma; el lector de pantalla lo oye como un solo elemento con el nombre de la app.
- Inicio de sesión: panel oscuro arriba (marca, píldora y frase de dos tonos) y el formulario en una tarjeta clara que monta sobre él. Frases en `TextosSesion.kt` / `TextosMarca.kt`.
- Íconos: Control fondo oscuro con anillo lima, Academy blanco con morado. Se regeneran con `scripts/iconos/generar-iconos.swift` a partir del logo oficial.

## Mínimos de UI nativa (cada pantalla)
- **Áreas táctiles:** 44×44 pt (iOS) y 48×48 dp (Android).
- **Texto que escala:** Dynamic Type (iOS) y escala de fuente del sistema (Android), sin cortarse con letra grande.
- **Lector de pantalla:** cada botón, campo, ícono con acción y QR lleva su etiqueta (VoiceOver / TalkBack). Los errores se anuncian (`liveRegion` en Android).
- **Contraste:** el lima (`ColoresAC.lima`) nunca va como texto sobre fondo claro; solo como fondo o indicador.
- **Patrones:** pestañas abajo; formularios en hoja (sheet) con botones fijos sobre el teclado; acción principal grande; listas en lugar de tablas.

El procedimiento para revisar una pantalla está en `/auditar-pantalla`.
