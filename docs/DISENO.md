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

**Estilos de la web (referencia):**
| App | Archivos |
|---|---|
| Control | `../../web/avantcode-control/frontend/src/estilos/sistema.css` (variables `--ac-*`), `control.css`, `tailwind.config.js` |
| Academy | `../../web/avantcode-academy/frontend/src/index.css`, `src/styles/` |

## Brechas conocidas (revisar con `/tokens-web`)
| Tema | Web | Apps | Qué hacer |
|---|---|---|---|
| Radios | `--ac-radio-sm` 12 · `--ac-radio` 20 · `--ac-radio-lg` 24 · `--ac-radio-xl` 32 (Academy `sitio.css`: 28 y 40) | ✅ Escala de la web (2026-12-11): `chico` 12 · `medio` 20 · `grande` 24 · `extra` 32 | — |
| Tipografía | Inter (texto) / Inter Tight (títulos) + `--ac-track-*` (solo en `estilos/demo/panel.css`; el resto son `em` sueltos) | ✅ Empaquetadas (2026-12-06): títulos en Inter Tight con tracking negativo, texto en Inter (`TemaAC.kt` / `Font.ac`) | — |
| Movimiento | `--ac-ease` y duraciones de .2s / .3s | Sin token | Solo si se agregan animaciones propias |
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
