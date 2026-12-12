# AvantCode Native · reglas del proyecto

Apps nativas de **AvantCode Control** y **AvantCode Academy**: núcleo Kotlin Multiplatform (`core/`, `apps/*/shared`), iOS en SwiftUI y Android en Jetpack Compose. Se trabaja por subplanes (SP-XX). **Control va primero.**

## Al empezar una sesión
1. Lee `docs/ESTADO.md`: subplan activo, pendientes y bloqueos.
2. Lee el subplan activo en `docs/subplanes/`.
3. Si existe `HANDOFF.md`, léelo: dice dónde se quedó la sesión anterior.

Dentro de `apps/control/iosApp/` y `apps/control/androidApp/` hay un `CLAUDE.md` con los patrones y trampas de cada plataforma. Se carga solo al trabajar ahí.

## Dónde vive cada cosa (una sola fuente por tema)
| Tema | Archivo |
|---|---|
| Visión, UX por app y roadmap | `docs/PLAN-MAESTRO.md` |
| Estructura, capas, librerías y decisiones técnicas | `docs/ARQUITECTURA.md` |
| Tokens, tema y reglas de UI nativa | `docs/DISENO.md` |
| Estado y **todos** los pendientes | `docs/ESTADO.md` |
| Historial fechado (solo se agrega) | `docs/BITACORA.md` |
| Detalle de cada objetivo | `docs/subplanes/SP-XX-*.md` (plantilla: `_PLANTILLA.md`) |
| Cambios que se piden al backend | `backend-changes/{control,academy}.md` |
| Dónde se quedó la última sesión | `HANDOFF.md` (se sobrescribe en cada cierre) |
| Cómo correr y probar todo | `README.md` y `scripts/pruebas-locales/README.md` |

No dupliques estado ni pendientes fuera de `ESTADO.md`. Un subplan cerrado (✅) es registro histórico: no se reescribe.

## Reglas que no se rompen
- **Nunca producción.** Instala y lanza solo la variante local: Android `mx.avantcode.control.local` (`installLocalDebug`) e iOS con el esquema «Control Local». Ya hubo un login accidental contra prod (BITACORA, 2026-12-06). Un hook en `.claude/settings.json` bloquea los comandos que abren la app de prod.
- **Solo datos ficticios:** cuentas `@ejemplo.mx` de «Empresa Demo» o `scripts/control-falso.js`. Nunca datos reales en docs, pruebas ni capturas.
- **Secretos fuera de git y de los docs:** `.env`, `.llave-kiosco`, `.secretos-2fa.json`, llaves de firma.
- **Contrato primero:** un endpoint nuevo o cambiado se escribe en `backend-changes/` **antes** de programarlo. El backend lo aprueba el usuario.
- **Sin dependencias nuevas sin preguntar.** Las versiones viven solo en `gradle/libs.versions.toml`.
- **Sin commits ni push** salvo que el usuario lo pida.

## Flujo de una funcionalidad (Definition of Done)
1. **Leer la web:** rutas del backend (`../../web/avantcode-<app>/backend/routes/`) y su pantalla en el frontend. Anotarlo en «Lo que dice el backend» del subplan.
2. **Compartido:** modelos, API, ViewModel y pruebas en `commonTest` (`ServidorFalso`).
3. **Android** (Compose): ciclo rápido.
4. **iOS** (SwiftUI): consume el mismo estado vía SKIE.
5. **Verificar** en las dos plataformas (sección siguiente). Sin las dos, no está terminado.
6. **Cerrar** con `/cerrar-tarea`.

## UI nativa
- **Regla de oro:** no calcar layouts de escritorio ni tablas densas de la web. Traducir a patrones nativos (listas, hojas, pestañas, botones grandes).
- Colores, espacios y radios solo desde `core:designsystem` (`Tokens.kt`), vía `TemaAC.kt` / `Tema.swift`. Nada de valores sueltos.
- Accesibilidad mínima: áreas táctiles de 44×44 pt (iOS) y 48×48 dp (Android), texto que escala (Dynamic Type / escala de fuente) y etiqueta de lector de pantalla en cada control.
- Textos que ven las dos plataformas van en `shared` (como `TextosJornada.kt`), para que digan lo mismo.

## Verificación con MCP
**`xcode`**
- Después de crear o refactorizar vistas SwiftUI, compila (`BuildProject`) y corrige tú mismo los errores y advertencias nuevos antes de dar la tarea por terminada.
- Si la vista tiene `#Preview`, renderízalo (`RenderPreview`). Hoy el proyecto no tiene previews.
- Si cambió `project.yml`, corre `xcodegen` antes de compilar.

**`mobile-mcp`**
- Úsalo al terminar una pantalla completa, en el simulador iOS **y** en el emulador Android. No tras cada cambio menor de texto o color: agrupa los cambios y valida al final. No reinicies el simulador sin necesidad.
- Lee la pantalla con `mobile_list_elements_on_screen`: etiquetas de accesibilidad y tamaño de las áreas táctiles.
- Toma captura (`mobile_take_screenshot`) solo para juzgar lo visual: alineación, contraste y elementos cortados.
- El procedimiento completo está en `/auditar-pantalla`.

## Skills externas
`swiftui-pro` y `modern-jetpack-compose` son guías generales: **las reglas de este archivo y de `docs/` mandan** cuando choquen (iOS 17 como mínimo, nombres en español, estructura de carpetas actual).

## Modelos de los subagentes
- **Opus:** planear un subplan nuevo, resolver un problema difícil (por ejemplo, concurrencia o permisos), o hacer cambios importantes o delicados (seguridad, sesión, kiosco, datos o contrato con el backend) donde un error cuesta caro.
- **Sonnet:** implementar y documentar en el día a día (por ejemplo, lo pendiente del subplan activo).
- **Haiku:** tareas mecánicas, de consulta o de espera (revisar el estado y decir qué sigue, vigilar el CI, búsquedas simples).

## Convenciones
- Todo en español: código (tipos, funciones, variables), docs y mensajes de commit.
- Carpetas por funcionalidad (`kiosco/`, `jornada/`, `registros/`…), iguales en Android e iOS.
- Errores del backend `{error, codigo}` → `AppError`. La UI decide el texto y el del servidor es el respaldo (`mensajeDe`).

## Comandos
```bash
./gradlew testAndroidHostTest                 # pruebas del código compartido (rápidas)
./gradlew iosSimulatorArm64Test               # las mismas, en el simulador iOS
./gradlew :apps:control:androidApp:installLocalDebug
cd apps/control/iosApp && xcodegen            # regenerar el proyecto de Xcode
```
La prueba de interfaz de iOS contra el backend real está en `scripts/pruebas-locales/README.md`.

## Trampas del código compartido y del entorno
- `jsonApi` tiene `encodeDefaults = false`: un campo con valor por omisión que el servidor necesita va con `@EncodeDefault`.
- Campos de texto: guarda el texto crudo y normaliza solo al validar o enviar. Reescribirlo en el ViewModel mientras el teclado compone pierde letras.
- `return null` dentro de una lambda necesita el tipo explícito (por ejemplo `List<Int>?`).
- En las pruebas, `MockEngine` usa el despachador de la prueba (`Dispatchers.Main`); si no, las aserciones llegan antes que la respuesta.
- Android en local llega a la Mac con `adb reverse` + `localhost`, nunca con `10.0.2.2` (bloqueado desde la API 37).
- `control-falso.js` y el backend real usan el mismo puerto 5200: solo uno a la vez.
- `./gradlew allTests` incluye iOS y falla sin Xcode; sin Xcode usa `testAndroidHostTest`.
- Antes de repetir un script de edición, revisa con `grep` si ya se aplicó: correrlo dos veces duplica bloques.
- La Mac tiene 8 GB: emulador (API 37 usa 4 GB) + simulador + Docker + Gradle no caben juntos y el emulador se cae. Verifica **una plataforma a la vez** (`./gradlew --stop`, apaga la otra). Si el emulador dice «multiple emulators», borra `~/.android/avd/Pixel_API_37.avd/*.lock`.
- Para probar «sin red» contra el backend local en Android, `svc wifi disable` no basta (`adb reverse` va por el cable): quita el reverse (`adb reverse --remove-all`) y apaga wifi y datos; al terminar, `./scripts/backend-local.sh`.
