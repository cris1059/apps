# HANDOFF · 2026-12-06

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan activo:** SP-05 (Control · kiosco, app-config, offline, push, diseño y accesibilidad).

**Última sesión:** reorganización de la documentación y de la configuración de Claude Code. No se tocó código.
- Nuevos: `CLAUDE.md` (raíz, `apps/control/iosApp/` y `apps/control/androidApp/`), `docs/ARQUITECTURA.md`, `docs/DISENO.md` y `docs/subplanes/_PLANTILLA.md`.
- `.claude/skills/`: `entorno`, `cerrar-tarea`, `auditar-pantalla` y `tokens-web` (del proyecto), más `swiftui-pro` y `modern-jetpack-compose` (externas).
- `.mcp.json` con `xcode` y `mobile-mcp`; hook que bloquea lanzar la app de prod.
- Las decisiones y trampas que vivían en este archivo se movieron a `ARQUITECTURA.md` y a los `CLAUDE.md`.

**Siguiente acción:** `/entorno`, luego `/tokens-web` y después `/auditar-pantalla Entrar` (primera de la lista del SP-05).

**Git:** primer commit en la rama `nativa` de `github.com/cris1059/apps` (`main` = Capacitor archivado, no se toca). Flujo: una rama por subplan o tarea (p. ej. `sp-05/diseno`) → pull request a `nativa`.

**Pendiente del usuario:** P13 (¿proteger `nativa`?), decisiones P7 y P11.
