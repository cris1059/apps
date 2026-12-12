---
name: cerrar-tarea
description: Cierra una tarea o una sesión de trabajo. Corre las pruebas que correspondan, actualiza el subplan, docs/ESTADO.md y docs/BITACORA.md, y reescribe HANDOFF.md. Úsala al terminar una funcionalidad o una pantalla, o cuando el usuario diga que cierra la sesión.
---

# /cerrar-tarea

## 1. Saber qué cambió
Revisa `git status --short` (y `git diff --stat` si ya hay commits). Clasifica los cambios: compartido, Android, iOS o solo docs.

## 2. Pruebas (solo las que tocan)
| Si cambió… | Corre |
|---|---|
| `core/` o `apps/*/shared` | `./gradlew testAndroidHostTest`. Si hay Xcode, también `./gradlew iosSimulatorArm64Test` |
| Android | `./gradlew :apps:control:androidApp:assembleLocalDebug` |
| iOS | Compila con el MCP de `xcode` (`BuildProject`) y corre el XCUITest del flujo afectado (comandos en `README.md` y `scripts/pruebas-locales/README.md`) |
| Solo docs | Nada |

Si algo falla, **detente**: informa la salida y no actualices los docs como si estuviera terminado.

## 3. Documentos (cada dato en su lugar)
1. **Subplan activo** (`docs/subplanes/SP-XX-*.md`):
   - Marca el checklist.
   - Agrega hallazgos nuevos.
   - Agrega una línea fechada en «Registro».
2. **`docs/ESTADO.md`:**
   - Fecha.
   - Estado del subplan en la tabla.
   - Indicadores: número de pruebas.
   - Pendientes que se abren o se cierran (con su número P#, B#, C#).
   - «Siguiente paso».
   - No dupliques pendientes en otro archivo.
3. **`docs/BITACORA.md`:** una entrada nueva al final con este formato:
   `## AAAA-MM-DD · SP-XX <tema>` → **Hecho** · **Problemas y solución** · **Verificación** (comandos y resultados reales).
   Es un registro que solo se agrega: no edites entradas anteriores.
4. **Lo permanente:**
   - Una decisión técnica vigente → `docs/ARQUITECTURA.md`.
   - Una trampa que se puede repetir y no se deduce del código → el `CLAUDE.md` de la plataforma (o el raíz si es del compartido o del entorno). Quita las que ya no apliquen.
   - Un endpoint nuevo → `backend-changes/`.
5. **`HANDOFF.md`:** reescríbelo completo con la misma estructura (unas 15 líneas): fecha, subplan activo, qué se hizo en la sesión, siguiente acción concreta y qué espera del usuario. Nada que ya esté en ESTADO o ARQUITECTURA.

## 4. Informe al usuario
Breve: qué quedó, resultado de las pruebas y siguiente paso. **No hagas commit** salvo que el usuario lo pida. Para subir, el usuario usa `/subir-cambios`.
