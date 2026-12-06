# Diseño · tokens y UI nativa

## Regla de oro
La web es la referencia de **negocio e identidad visual**, no de layout. No se calcan layouts de escritorio ni tablas densas: cada flujo se traduce a patrones nativos de iOS (SwiftUI) y Android (Material 3).

## Fuente única de tokens
```
web: --ac-* en sistema.css  ──(a mano, con /tokens-web)──►  core:designsystem/Tokens.kt
                                                              ├─► Android: apps/*/androidApp/.../tema/TemaAC.kt (MaterialTheme)
                                                              └─► iOS:     apps/*/iosApp/.../Comun/Tema.swift (Color.ac*, Espacio, Radio)
```
- **`Tokens.kt` es la única fuente** en las apps (`ColoresAC`, `EspaciadoAC`, `RadiosAC`, `TipografiaAC`). No se crea un `tokens.json` ni otro archivo paralelo: duplicaría la fuente.
- Las pantallas no llevan colores, espacios ni radios sueltos: siempre desde el tema.
- Los colores de estado (`exito`, `error`, `aviso`) no existen en la web; se definieron para las apps.

**Estilos de la web (referencia):**
| App | Archivos |
|---|---|
| Control | `../../web/avantcode-control/frontend/src/estilos/sistema.css` (variables `--ac-*`), `control.css`, `tailwind.config.js` |
| Academy | `../../web/avantcode-academy/frontend/src/index.css`, `src/styles/` |

## Brechas conocidas (revisar con `/tokens-web`)
| Tema | Web | Apps | Qué hacer |
|---|---|---|---|
| Radios | `--ac-radio-sm` 12 · `--ac-radio` 20 · `--ac-radio-lg` 24 · `--ac-radio-xl` 32 | `chico` 8 · `medio` 12 · `grande` 20 | **No coinciden.** Decidir si las apps siguen la escala de la web |
| Tipografía | Inter (texto) / Inter Tight (títulos) + `--ac-track-*` (espaciado de letras) | Fuente del sistema; sin escala tipográfica ni tracking | Decidir si se empaqueta Inter (pendiente desde SP-02) |
| Movimiento | `--ac-ease` | Sin token | Solo si se agregan animaciones propias |
| Modo oscuro | La web no tiene | Solo claro | Decisión de producto antes de la beta (no inventar paleta oscura) |

## Mínimos de UI nativa (cada pantalla)
- **Áreas táctiles:** 44×44 pt (iOS) y 48×48 dp (Android).
- **Texto que escala:** Dynamic Type (iOS) y escala de fuente del sistema (Android), sin cortarse con letra grande.
- **Lector de pantalla:** cada botón, campo, ícono con acción y QR lleva su etiqueta (VoiceOver / TalkBack). Los errores se anuncian (`liveRegion` en Android).
- **Contraste:** el lima (`ColoresAC.lima`) nunca va como texto sobre fondo claro; solo como fondo o indicador.
- **Patrones:** pestañas abajo; formularios en hoja (sheet) con botones fijos sobre el teclado; acción principal grande; listas en lugar de tablas.

El procedimiento para revisar una pantalla está en `/auditar-pantalla`.
