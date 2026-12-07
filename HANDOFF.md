# HANDOFF · 2026-12-06

Dónde se quedó la última sesión. Lo reescribe `/cerrar-tarea`. Estado y pendientes: `docs/ESTADO.md`. Reglas: `CLAUDE.md`.

**Subplan activo:** SP-05 (Control · kiosco, app-config, offline, push, diseño y accesibilidad).

**Última sesión:** íconos, marca y tipografía de Control y Academy.
- **Íconos:** Control B (fondo oscuro con anillo lima) y Academy A (blanco con morado), hechos a partir del logo oficial. Generador en `scripts/iconos/`.
- **Marca:** «ΛVΛNTCONTROL» / «ΛVΛNTACADEMY» como `Marca.jsx`. El inicio de sesión lleva panel oscuro, píldora y la frase que confirmó el usuario.
- **Tipografía:** Inter + Inter Tight empaquetadas en las dos apps.
- **Pruebas:** 107 compartidas, builds limpios y `FlujoEmpresaDemoUITests` 3/3. Una corrida falló una vez por un toque que no llegó (intermitente).

**Siguiente acción:** el aviso de «contraseña cambiada» en Perfil y el subtítulo de Cambiar contraseña igual a la web. Cuando exista el inicio de sesión de Academy (SP-07), su panel ya tiene frase en `TextosMarca.kt`.

**Por confirmar en un iPhone real:** que el teclado salga claro y que «¿Guardar contraseña?» se vea bien. La pantalla de entrar pide modo oscuro para que la hora salga clara.

**Git:** repo `github.com/cris1059/apps`, rama base `nativa` (`main` = Capacitor archivado, no se toca). Los cambios se suben **solo cuando el usuario lo pide**, con `/subir-cambios`. PR #2 y #3 ya fusionados. **Rama actual:** `sp-05/marca`.

**Pendiente del usuario:**
- P11 (radios, modo oscuro, colores de estado, altura de botón), P13 y P7.
- P9 y P14: probar en un iPhone real Face ID y la cámara negada del lector QR.
- Aprobar B1–B3 y C1–C4.
