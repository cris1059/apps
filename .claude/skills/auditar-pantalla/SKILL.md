---
name: auditar-pantalla
description: Audita una pantalla móvil ya construida (Android y iOS) contra su equivalente en la web, los tokens de core:designsystem y los mínimos de accesibilidad. Entrega un diagnóstico antes de tocar código y valida al final con los MCP de xcode y mobile-mcp. Úsala cuando se pida revisar, nivelar o pulir una pantalla, o para una auditoría de diseño y accesibilidad.
argument-hint: "<pantalla> (p. ej. Hoy, Registros, Kiosco)"
---

# /auditar-pantalla <pantalla>

Referencias: `docs/DISENO.md` (tokens y mínimos), el `CLAUDE.md` de cada plataforma y las skills `swiftui-pro` y `modern-jetpack-compose`.

## 1. Ubicar los archivos
- **Android:** `apps/control/androidApp/src/main/kotlin/mx/avantcode/control/android/<funcionalidad>/`
- **iOS:** `apps/control/iosApp/Control/<Funcionalidad>/`
- **Compartido:** el ViewModel y los textos en `apps/control/shared/`.
- **Web equivalente:** `../../web/avantcode-control/frontend/src/paginas/…` (el subplan de esa funcionalidad dice cuál es).

## 2. Revisar (solo leer)
1. **Contra la web:** ¿está el mismo flujo y las mismas reglas de negocio? Que tenga el mismo layout **no** es la meta: la meta es un patrón nativo (regla de oro).
2. **Tokens:** busca valores sueltos.
   - Android: `Color(0x`, `.dp` con números fuera de `EspaciadoAC` / `RadiosAC`, `RoundedCornerShape(` con literales.
   - iOS: `Color(red:`, `.padding(` con números, `cornerRadius(` con literales.
   - Todo debe salir de `TemaAC.kt` / `Tema.swift`.
3. **Código:**
   - Aplica `modern-jetpack-compose` a los archivos Android y `swiftui-pro` a los de iOS.
   - Carga solo sus referencias de `accessibility`, `design` y las que apliquen.
   - Las convenciones del proyecto mandan: iOS 17, nombres en español, carpetas actuales.
4. **Accesibilidad:**
   - Etiquetas de lector de pantalla en botones, campos, íconos, el QR y los gestos (pulsación larga).
   - Áreas táctiles de 44 pt / 48 dp.
   - Letra grande sin cortes.
   - Contraste (lima nunca como texto sobre claro).

## 3. Diagnóstico (antes de modificar)
Entrega una tabla breve por plataforma: **problema · archivo:línea · severidad (alta/media/baja) · cambio propuesto**. Al final, los 3 cambios de más impacto.
**Espera la aprobación del usuario** antes de editar. No mezcles modernizaciones que no se pidieron.

## 4. Aplicar y verificar
1. Primero los cambios en el compartido, si los hay; luego Android y luego iOS.
   - **Varias pantallas a la vez:** aplica todas primero, con subagentes en Sonnet (los que editan en paralelo no compilan), y luego haz **una sola** ronda de compilación y pruebas. Compilar tras cada cambio cuesta demasiado tiempo.
2. **iOS:** compila con el MCP de `xcode` (`BuildProject`) y corrige errores y advertencias nuevos. Si hay `#Preview`, renderízalo.
3. **Validación en equipo**, una sola vez al final de la pantalla (no tras cada ajuste menor):
   - `mobile_list_available_devices` → simulador iOS y emulador Android.
   - Instala o abre **solo la variante local** (`mx.avantcode.control.local` / «Control Local»).
   - `mobile_list_elements_on_screen`: cada control interactivo con etiqueta clara y tamaño ≥ 44 pt / 48 dp.
   - `mobile_take_screenshot`: alineación, contraste y que nada quede cortado.
   - Repite con letra grande si la pantalla tiene mucho texto (Android: `adb shell settings put system font_scale 1.3`; vuelve a 1.0 al terminar).
4. Marca la pantalla en el checklist del subplan activo (`docs/ESTADO.md`) y cierra con `/cerrar-tarea`.
