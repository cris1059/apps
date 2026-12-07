# HANDOFF · 2026-12-06

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan activo:** SP-05 (Control · kiosco, app-config, offline, push, diseño y accesibilidad).

**Última sesión:** íconos, marca y tipografía (PR #4), y luego el aviso de contraseña cambiada en Perfil (sin commit).
- **Aviso:** al guardar la contraseña desde Perfil se muestra el mensaje de la web. Hay uno para «cambió» y otro para «ya puedes entrar con tu correo», y se borra al salir de la pestaña.
- **Formulario:** el título y el subtítulo siguen `MiCuenta.jsx` («Crear contraseña» para quien entra desde Mi AvantCode).
- **Pruebas:** 111 compartidas. Se probó en el emulador con `control-falso.js` y con el XCUITest de Seguridad en iOS. El backend real quedó levantado otra vez.

**Siguiente acción:** SP-05 no tiene más trabajo sin bloqueo (P7, P10, C1–C6). Falta que el usuario elija entre preparar SP-06 (beta) o empezar SP-07 (Academy).

**Por confirmar en un iPhone real:** que el teclado salga claro y que «¿Guardar contraseña?» se vea bien en el inicio de sesión.

**Git:** repo `github.com/cris1059/apps`, rama base `nativa` (`main` = Capacitor archivado, no se toca). Los cambios se suben **solo cuando el usuario lo pide**, con `/subir-cambios`. PR #2 y #3 ya fusionados. **PR abierto:** [#4](https://github.com/cris1059/apps/pull/4) `sp-05/marca` → `nativa`, CI en verde (pendiente de merge por el usuario).

**Pendiente del usuario:**
- P11 (radios, modo oscuro, colores de estado, altura de botón), P13 y P7.
- P9 y P14: probar en un iPhone real Face ID y la cámara negada del lector QR.
- Aprobar B1–B3 y C1–C4.
