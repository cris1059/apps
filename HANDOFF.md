# HANDOFF · 2026-12-12

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan activo:** SP-05 (Control). Decisión del usuario: terminar Control antes de Academy.

**Última sesión (11–12 dic):** backend de la app (C1–C4, C6, C8, C9, B2, B3, T1) en la rama local `app-nativa/control` de `web/avantcode-control`, sin commit; en la app, sesión larga, cola sin conexión, rechazados, confirmación al salir con pendientes y diseño P11. Verificado en el emulador y el simulador contra el backend real.

**Siguiente acción (orden que pidió el usuario):**
1. Paso 3, subir cambios: PR del backend `app-nativa/control` → `main` del repo web (el usuario lo revisa con el documento enlazado en ESTADO). Luego la app con `/subir-cambios` (rama `sp-05/marca`; el PR #4 sigue abierto, lo fusiona el usuario).
2. Paso 5, SP-06 (beta): crear el subplan y preparar firma, fichas, privacidad y cuenta demo (C7).

**El usuario trabaja en paralelo:** cuentas P4/P5 (tiendas) y P10 (Firebase / APNs).

**Pendiente de decisión del usuario:** P15 (alerta de «marcajes por revisar» en el panel) y P16 (jornadas abiertas varios días, visto con 127 h en datos de prueba).

**Entorno:** el backend real queda levantado en :5200 con los cambios. La Mac tiene 8 GB: una plataforma a la vez al verificar.
