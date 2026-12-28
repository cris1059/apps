# HANDOFF · 2026-12-16

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan:** [SP-06B](docs/subplanes/SP-06B-control-diseno-ux.md) ✅ cerrado hoy. Todo sigue sin commit en `sp-05/app-nativa` (unos 130 archivos: pasos 1 a 7 y el cierre).

**Última sesión:** decisiones del usuario aplicadas: P27 («Distancia a la zona» desde Equipo), P28 (sin «En su zona» en correcciones sin ubicación), D5 («Compartir el periodo» como texto) y lima en todos los diálogos de Android, con el selector de hora en los colores de la marca. C12 aprobado para programarse con el despliegue. Última corrida de pruebas: 244 compartidas en verde, `assembleLocalDebug` OK, `FlujoEmpresaDemoUITests` 4/4. El cierre final solo actualizó docs (sin volver a correr pruebas).

**Siguiente acción:**
1. Si el usuario lo pide, commit con `/subir-cambios`.
2. Retomar C7/C10/C11 (esperan aprobación), P16 (decisión) y P21 (nombre en tienda).

**Pendiente de prueba manual (usuario):** TalkBack en contraseña y PIN (Android); vibración (E1) en un iPhone real; esqueletos con red lenta; diálogo de salir del kiosco en lima (Android).

**Entorno:** backend real en :5200 (Docker), panel :1063. Simulador y emulador apagados. Una plataforma a la vez (8 GB). En el emulador, el admin aceptó el aviso de ubicación.

**Git:** PR abiertos: app [#5](https://github.com/cris1059/apps/pull/5) y backend [cris1059/avantcode-control#1](https://github.com/cris1059/avantcode-control/pull/1).
