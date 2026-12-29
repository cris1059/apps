# Android · Control (Compose)

- Flavors `local` (`mx.avantcode.control.local`, backend :5200 por `adb reverse`) y `prod`. **Para probar, siempre `installLocalDebug`.**
- Para lanzar la app, usa `adb shell am start -n mx.avantcode.control.local/...` explícito. Sin `-n`, el emulador puede dar un ANR del System UI.
- Antes de probar contra el backend de la Mac, corre `./scripts/backend-local.sh` (`adb reverse`). Hay que repetirlo cada vez que arranca el emulador.
- Tema: `tema/TemaAC.kt` (Material 3 con `ColoresAC`). El lima solo va de fondo (`secondaryContainer`), nunca como texto sobre claro. Sin el tinte morado de Material.
- Compose BOM y AGP están en `gradle/libs.versions.toml`. `modern-jetpack-compose` asume el BOM 2024: aquí mandan las versiones del catálogo.

## Patrones
- Los ViewModels son los compartidos de `apps/control/shared`. Se observan con `collectAsStateWithLifecycle`.
- Los campos de texto usan la API nueva (`TextFieldState`, `OutlinedSecureTextField`). El patrón `value`/`onValueChange` está obsoleto en Compose 1.13.
- Los errores se anuncian a TalkBack con `liveRegion`.
- Un secreto va siempre con `Campo(secreto = true)`, no con `OutlinedSecureTextField` directo: Compose solo tapa lo que dibuja y TalkBack leería el texto real. `Campo` le manda puntos mientras está oculto.
- Una hoja con formulario lleva los botones fijos abajo con `imePadding`, fuera del scroll, y el error junto a ellos.

## Trampas
- `Icons.*.Backspace` no está en `material-icons-core`: usa `Icons.Outlined.Clear`.
- `rememberModalBottomSheetState` está marcado como obsoleto. Se deja con `@Suppress` hasta que el reemplazo sea estable.
- Una captura en blanco tras reinstalar en el emulador sin ventana es una superficie vieja de WindowManager, no un error de la app. Se arregla abriendo la app en frío.
- El selector de fecha sale en el idioma del teléfono (el emulador está en inglés).
- Jalar para recargar lo pone `InicioPantalla` (dueña del `verticalScroll` de cada pestaña). Un `PullToRefreshBox` dentro de un `verticalScroll` no recibe el gesto: no lo agregues en los `*Contenido`.
- `FLAG_SECURE` (privacidad en apps recientes) solo se activa en compilaciones no depurables; en `localDebug` las capturas de mobile-mcp funcionan.
- Sobre un fondo oscuro arriba (panel del inicio de sesión) los íconos de la barra de estado se cambian con `WindowCompat.getInsetsController(...).isAppearanceLightStatusBars = false` en un `DisposableEffect`, y se regresan al salir.
- `SesionActiva` saca a `InicioPantalla` de la composición mientras se cambia la contraseña; lo envuelve un `SaveableStateHolder` para que al volver siga en la misma pestaña. Si quitas el titular, vuelve a Hoy y el aviso de Perfil no se ve.
- Inter / Inter Tight van en `res/font/` y las usa la tipografía de `TemaAC.kt`; no pongas `fontFamily` suelto salvo en la marca (`comun/Marca.kt`).
- Los botones de un diálogo van con `BotonAC(variante = VarianteBoton.Texto)`, no con `TextButton` (D9: lima al presionar; `colorTextoReposo` para el rojo de una acción destructiva).
- `TimePickerDefaults.colors` (Material 3 1.5.0): los colores de lo no elegido no llevan «Unselected» (`clockDialContentColor`, `periodSelectorContainerColor`, `timeSelectorContainerColor`…). El selector de hora usa `coloresReloj()` en `RegistrosContenido.kt`.
- Las horas que ve la persona pasan por `formatoHora(hhmm, DateFormat.is24HourFormat(contexto))`: con 12 h ocupan más ancho, revisa que la fila quepa.
