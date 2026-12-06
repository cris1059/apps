# HANDOFF · 2026-12-06

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan activo:** SP-05 (Control · kiosco, app-config, offline, push, diseño y accesibilidad).

**Última sesión:** `/tokens-web` y limpieza de valores sueltos.
- **Tokens nuevos en `Tokens.kt`:** `ColoresAC.*Texto` y `OpacidadesAC`.
- **Pantallas:** las de Control (Android e iOS) y Academy iOS ya no tienen colores ni opacidades sueltos. Academy iOS tiene su propio `Comun/Tema.swift`.
- **Accesibilidad:** el botón «Corregir» de Registros en iOS pasa de 36×36 a 44×44.
- **Nueva skill `/subir-cambios`:** rama, commit, push y pull request a `nativa`. Solo la lanza el usuario.
- **Pruebas:** 85 en Android y 85 en iOS, en verde. Las 3 de interfaz de Empresa Demo pasan contra el backend real. Las dos apps iOS compilan sin advertencias.

**Sin commit:** todo lo anterior está en el árbol de trabajo de `nativa`. Se sube cuando el usuario escriba `/subir-cambios`.

**Siguiente acción:** `/auditar-pantalla Entrar`. El entorno sigue arriba: backend :5200 y emulador con `adb reverse`.

**Git:** repo `github.com/cris1059/apps`, rama base `nativa` (`main` = Capacitor archivado, no se toca). Los cambios se suben **solo cuando el usuario lo pide**, con `/subir-cambios`.

**Pendiente del usuario:**
- P11, que ahora también incluye colores de estado, altura de botón y acentos.
- P13 y P7.
- Aprobar B1–B3 y C1–C4.
