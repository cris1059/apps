---
name: tokens-web
description: Compara los tokens visuales del código fuente de la web (variables --ac-*, tailwind.config.js) con core:designsystem/Tokens.kt y con los temas TemaAC.kt / Tema.swift, y reporta diferencias y valores sueltos. Úsala al empezar trabajo de diseño o cuando cambien los estilos globales de la web.
argument-hint: "[control|academy]  (por omisión: control)"
---

# /tokens-web

Lee el **código fuente local** de la web, no el sitio publicado: es más exacto, no requiere navegador y no toca producción.

## 1. Leer la web (solo lectura)
- **Control:**
  - `../../web/avantcode-control/frontend/src/estilos/sistema.css`: el bloque `:root` con `--ac-*`.
  - `tailwind.config.js`: colores `primary`, `gray`, `tinta`.
  - `control.css`
- **Academy:** `../../web/avantcode-academy/frontend/src/index.css` y `src/styles/`.

Extrae: colores, familias y tracking tipográfico, radios, sombras y elevaciones, y curvas de movimiento.

## 2. Comparar
| Contra | Qué revisar |
|---|---|
| `core/designsystem/src/commonMain/kotlin/mx/avantcode/core/designsystem/Tokens.kt` | Valor por valor: falta, sobra o es diferente |
| `apps/*/androidApp/.../tema/TemaAC.kt` y `apps/*/iosApp/.../Comun/Tema.swift` | Que **consuman** `Tokens.kt` y no repitan valores |
| Pantallas (`grep`) | Literales de color, espacio o radio fuera del tema |

## 3. Reportar
- Una tabla **token web · valor · token app · valor · acción**. Acciones: igualar, agregar, dejar (con motivo) o decidir (usuario).
- La lista de valores sueltos, con `archivo:línea`.
- Lo que sea decisión de producto (escala de radios, empaquetar Inter, modo oscuro) se anota en P11 de `docs/ESTADO.md`. No lo decidas tú.

## 4. Aplicar (solo con aprobación)
- Cambia **solo** `Tokens.kt` y los temas. `Tokens.kt` es la única fuente: no crees `tokens.json` ni otro archivo paralelo.
- Corre `./gradlew testAndroidHostTest` y compila iOS (MCP de `xcode`).
- Actualiza la tabla «Brechas conocidas» de `docs/DISENO.md`.
