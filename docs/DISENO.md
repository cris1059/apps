# Diseño · tokens y UI nativa

## Regla de oro
La web es la referencia de **negocio e identidad visual**, no de layout. No se calcan layouts de escritorio ni tablas densas: cada flujo se traduce a patrones nativos de iOS (SwiftUI) y Android (Material 3).

## Fuente única de tokens
```
web: --ac-* en sistema.css  ──(a mano, con /tokens-web)──►  core:designsystem/Tokens.kt
                                                              ├─► Android: apps/*/androidApp/.../tema/TemaAC.kt (MaterialTheme)
                                                              └─► iOS:     apps/*/iosApp/.../Comun/Tema.swift (Color.ac*, Opacidad, Espacio, Radio)
```
- **`Tokens.kt` es la única fuente** en las apps (`ColoresAC`, `OpacidadesAC`, `EspaciadoAC`, `RadiosAC`, `TipografiaAC`). No se crea un `tokens.json` ni otro archivo paralelo: duplicaría la fuente.
- Las pantallas no llevan colores, espacios ni radios sueltos: siempre desde el tema.
- Los colores de estado (`exito`, `error`, `aviso`) se definieron para las apps, pero la web sí tiene estados en `control.css` (error #b42318, ok #0b655d, aviso #8a5a00, con fondos claros). Cuál manda: P11.

**Estilos de la web (referencia):**
| App | Archivos |
|---|---|
| Control | `../../web/avantcode-control/frontend/src/estilos/sistema.css` (variables `--ac-*`), `control.css`, `tailwind.config.js` |
| Academy | `../../web/avantcode-academy/frontend/src/index.css`, `src/styles/` |

## Brechas conocidas (revisar con `/tokens-web`)
| Tema | Web | Apps | Qué hacer |
|---|---|---|---|
| Radios | `--ac-radio-sm` 12 · `--ac-radio` 20 · `--ac-radio-lg` 24 · `--ac-radio-xl` 32 (Academy `sitio.css`: 28 y 40) | `chico` 8 · `medio` 12 · `grande` 20 | **No coinciden.** Decidir si las apps siguen la escala de la web |
| Tipografía | Inter (texto) / Inter Tight (títulos) + `--ac-track-*` (solo en `estilos/demo/panel.css`; el resto son `em` sueltos) | ✅ Empaquetadas (2026-12-06): títulos en Inter Tight con tracking negativo, texto en Inter (`TemaAC.kt` / `Font.ac`) | — |
| Movimiento | `--ac-ease` y duraciones de .2s / .3s | Sin token | Solo si se agregan animaciones propias |
| Colores de estado | `control.css`: #b42318 / #0b655d / #8a5a00 sobre fondos claros | `exito` / `error` / `aviso` (+ `*Texto` y `OpacidadesAC.fondo*`) | Decidir cuál manda (P11) |
| Acentos | tailwind `teal` (50/500/700) y `violeta` | Sin token | Decidir si entran (P11) |
| Altura de botón | — | 48, 52, 56, 60 y 64 sueltos (Android: 52 y 56 según pantalla) | Decidir si se tokeniza (P11) |
| Modo oscuro | La web no tiene | Solo claro | Decisión de producto antes de la beta (no inventar paleta oscura) |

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
