# HANDOFF · 2026-12-29

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan:** [SP-06](docs/subplanes/SP-06-control-beta.md), bloque A.

**Última sesión:** TalkBack ya no lee la contraseña ni el PIN ocultos; el ojo dice «Mostrar PIN» donde toca; «Control» bajo el ícono en las dos plataformas; P16 escrito como propuesta C13. El 2026-12-29 se corrieron las pruebas de iOS que faltaban (compartidas y `FlujoEmpresaDemoUITests`), en verde. Detalle en `docs/BITACORA.md`.

**Siguiente acción:**
1. Revisar el CI del PR de esta rama; el merge lo hace el usuario.
2. Con su aprobación, programar C7, C10 y C13 en la rama del backend. C11 es opcional: se recomienda dejarlo para después.
3. Capturas de tienda con Empresa Demo.

**Espera del usuario:** aprobar C7, C10, C11 y C13 (y el margen de 6 h); categoría de la tienda.

**Pendiente de prueba manual (usuario):** gestor de contraseñas en un Android real (que guarde la contraseña y no puntos); vibración (E1) en un iPhone real; esqueletos con red lenta; diálogo de salir del kiosco en lima (Android); teclado del kiosco con TalkBack.

**Entorno:** backend real, emulador y simulador apagados. Una plataforma a la vez (8 GB).

**Git:** rama `sp-06/talkback-secretos` (desde `nativa`, con el PR #6 fusionado), con PR abierto hacia `nativa`. También abierto: backend [cris1059/avantcode-control#1](https://github.com/cris1059/avantcode-control/pull/1).
