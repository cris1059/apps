# HANDOFF · 2026-12-06

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan activo:** SP-05 (Control · kiosco, app-config, offline, push, diseño y accesibilidad).

**Última sesión:** `/auditar-pantalla` en todas las pantallas de Control (SP-01 a SP-05), en Android e iOS.
- **Pantallas:** Entrar · Dos pasos · Contraseña, Hoy, Registros, Avisos e Inicio, Perfil · PIN · Bloqueo y Kiosco · Actualizar quedaron niveladas en accesibilidad, tokens y textos compartidos. Las 17 decisiones se aplicaron con la recomendación.
- **Forma de trabajo:** 5 subagentes Sonnet editaron en paralelo sin compilar y luego hubo **una sola** ronda de compilación y pruebas. Quedó en la memoria y en `/auditar-pantalla`.
- **Pruebas:** 107 compartidas en verde; Android y las dos apps iOS compilan; mobile-mcp en el emulador; `FlujoEmpresaDemoUITests` 3/3 contra el backend real.

**Siguiente acción:** íconos de Control y Academy (adaptive icon en Android, AppIcon en iOS). Después, el aviso de «contraseña cambiada» en Perfil y alinear el subtítulo de Cambiar contraseña con la web.

**Git:** repo `github.com/cris1059/apps`, rama base `nativa` (`main` = Capacitor archivado, no se toca). Los cambios se suben **solo cuando el usuario lo pide**, con `/subir-cambios`. PR #2 (`sp-05/tokens`) ya fusionado. Esta sesión va en la rama `sp-05/auditoria`.

**Pendiente del usuario:**
- P11 (radios, Inter, modo oscuro, colores de estado, altura de botón), P13 y P7.
- P9 y P14: probar en un iPhone real Face ID y la cámara negada del lector QR.
- Aprobar B1–B3 y C1–C4.
