# SP-02 · Control · Autenticación completa

**Objetivo:** entrar a Control con todos los casos del backend: correo y contraseña, verificación en dos pasos, contraseña temporal (primer acceso), restaurar sesión, cambio de contraseña, cerrar sesión y desbloqueo biométrico.
**Criterio de terminado:** todos los flujos probados en Android e iOS contra el backend (real o `scripts/control-falso.js`).
**Estado:** ✅ Compartido + Android + iOS (falta Face ID en iPhone real)

## Lo que dice el backend (fuente: `web/avantcode-control/backend/routes/auth.js`, `routes/cuenta.js`, `middleware/auth.js`)
| Endpoint | Respuesta | Notas |
|---|---|---|
| `POST /auth/entrar` `{correo, contrasena}` | `{dos_pasos, desafio}` o `{token, usuario, empresa}` | 401 `DATOS_INCORRECTOS`, `TEMPORAL_VENCIDA`; 403 `EMPRESA_SUSPENDIDA`, `EMPRESA_PENDIENTE`, prueba terminada; 429 `DEMASIADOS_INTENTOS` (10 en 15 min por IP + cuenta) |
| `POST /auth/dos-pasos` `{desafio, codigo}` | igual que entrar | 401 `CODIGO_INCORRECTO`, `DESAFIO_VENCIDO` (5 min). Acepta TOTP de 6 dígitos o respaldo de 8 |
| `GET /auth/yo` | `{usuario (+con_contrasena), empresa}` | Acepta token `sesion` o `cambio` |
| `POST /cuenta/primer-acceso` `{nueva}` | `{token, usuario, empresa}` | Solo con token `cambio` (30 min). 400 `CONTRASENA_DEBIL` |
| `POST /cuenta/contrasena` `{actual, nueva}` | `{token, …}` | Cierra las demás sesiones (sube `version_sesion`). 400 `ACTUAL_INCORRECTA` |
| Cualquier ruta con sesión | 401 `SESION_VENCIDA` / `SIN_SESION` | Token de 12 h, sin renovación |

## Checklist

### Compartido (`apps/control/shared`) ✅
- [x] Modelos `Usuario`, `Empresa`, `Perfil` (JSON del backend)
- [x] `AuthApi`: entrar, dos-pasos, yo, primer-acceso, contraseña
- [x] `EstadoControl`: `Iniciando → SinSesion → Desafio2FA → DebeCrearContrasena → Activa`
- [x] `SesionControl`: dueño del estado; guarda token y perfil cifrados; `restaurar()` al abrir:
  - sin red o 5xx → abre con el perfil guardado
  - 401 o 403 → cierra la sesión y muestra el motivo del servidor
- [x] `ReglasContrasena`: copia exacta de `problemaContrasena()` del backend, para avisar mientras se escribe
- [x] `mensajeDe(AppError)`: usa el texto del servidor; si no hay, uno genérico
- [x] ViewModels: `RaizViewModel`, `EntrarViewModel`, `DosPasosViewModel` (envía solo con 6 dígitos), `ContrasenaViewModel` (primer acceso o cambio), `PerfilViewModel`
- [x] `core:network` conserva el `codigo` de los 401 (antes se perdía y no se distinguía «datos incorrectos» de «sesión vencida»)
- [x] **20 pruebas nuevas** (9 de reglas de contraseña + 11 de flujo de sesión con servidor simulado). Total del repo: 31

### Android (`apps/control/androidApp`) ✅
- [x] Navegación por estado (`RaizControl`): sin back stack entre login y app
- [x] Pantallas: Entrar, Dos pasos, Crear/Cambiar contraseña, Inicio con pestañas (Hoy · Registros · Avisos · Perfil)
- [x] Perfil: datos, cambiar contraseña, desbloqueo biométrico, cerrar sesión, versión y ambiente
- [x] Biometría: `BiometricPrompt` con huella/rostro o PIN del equipo; bloquea al abrir en frío y al volver de segundo plano
- [x] Campos con la API nueva de Compose (`TextFieldState`, `OutlinedSecureTextField`)
- [x] Errores anunciados por TalkBack (`liveRegion`)
- [x] Probado en el emulador (API 37) con `scripts/control-falso.js`: los 5 flujos, error de código 2FA, regla de contraseña en vivo, contraseña actual incorrecta, reabrir en frío con sesión, cerrar sesión, bloqueo con PIN
- [x] Probado contra **producción**: «Los datos de acceso no son correctos» con una cuenta inexistente

### iOS ✅
- [x] Pantallas SwiftUI con los mismos ViewModels (`Sesion/EntrarView`, `DosPasosView`, `ContrasenaView`, `Inicio/PerfilView`)
- [x] Face ID / Touch ID con `LocalAuthentication` (`Seguridad/Biometria`, `BloqueoView`)
- [x] `AlmacenSeguroIos` (Keychain) usado en el login de la prueba de interfaz
- [x] 2FA, primer acceso y cambio de contraseña probados en simulador (`ControlUITests/FlujoSeguridadUITests`, en verde)
- [ ] Bloqueo con Face ID: falta probarlo en un iPhone real. Xcode 27.2 no trae la app Simulator para registrar Face ID; sin rostro registrado la app pide el código del equipo (correcto) y la prueba se salta

## Decisiones
| Decisión | Por qué |
|---|---|
| El desafío 2FA vive solo en memoria | Dura 5 min. Si la app se cierra, se vuelve a entrar |
| Perfil guardado en `AlmacenSeguro` (cifrado), no en `Preferencias` | Tiene nombre y correo (datos personales) |
| Al cerrar sesión se apaga la biometría | La siguiente persona en el equipo no hereda la configuración |
| «Olvidé mi contraseña» solo muestra texto | Control no tiene restablecimiento por correo: el administrador envía una temporal |
| Backend local por `adb reverse` + `localhost` (no `10.0.2.2`) | Desde la API 37, `10.0.2.2` es «red local» y la petición se bloquea sin `ACCESS_LOCAL_NETWORK`. `localhost` no lo necesita y sirve también con teléfonos por USB |

## Fuera de este subplan
- Entrar desde Mi AvantCode (`POST /auth/sso` con `pase`): necesita App Links / Universal Links → SP-05.
- Renovar el token (`/auth/renovar`): cambio de backend ya listado → SP-04.
- Aviso de ubicación (`AVISO_UBICACION`): lo pide `/jornada/marcar` → SP-03.
- Modo oscuro y tipografía Inter: con el diseño visual, antes de la beta (SP-05).

## Cómo probar
```bash
node scripts/control-falso.js                 # terminal 1: backend falso en :5200
./scripts/backend-local.sh                    # conecta el emulador con la Mac
./gradlew :apps:control:androidApp:installLocalDebug
# ana@demo.mx / Secreta123 · dos@demo.mx (código 123456) · temporal@demo.mx (cualquier contraseña)
```

## Registro
- 2026-12-04: compartido y Android completos y probados. iOS pendiente de Xcode.
- 2026-12-06: iOS al día; login y perfil probados con XCUITest.
