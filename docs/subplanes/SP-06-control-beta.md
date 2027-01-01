# SP-06 · Control · Beta y publicación

**Objetivo:** las personas de la empresa piloto instalan AvantCode Control desde TestFlight y Google Play (prueba interna), lo usan en su jornada real, y al final la app queda publicada en la App Store y en Google Play.
- Builds de release firmados, optimizados (R8 / Release) y probados contra el backend local antes de subirlos.
- Privacidad declarada igual en las dos tiendas: manifiesto de Apple, etiquetas de privacidad, «Seguridad de los datos» de Play y aviso de privacidad que nombra la app.
- Fichas, capturas (solo Empresa Demo) y notas para revisión listas en texto.
- Una cuenta demo estable en producción (C7) con la que Apple y Google entran sin depender de nadie.

**Criterio de terminado:**
1. **Beta:** el build `1.0.0` está en TestFlight (externo) y en Play (prueba interna o cerrada). La empresa piloto lo usa al menos 2 semanas sin fallas que bloqueen marcar. P9 y P14 se probaron en un iPhone real.
2. **Publicación:** Control aprobado y visible en la App Store y en Google Play (con despliegue gradual en Play).
3. Antes de subir: el build optimizado pasa en Android (`localRelease`) **y** en iOS (configuración de release local) contra el backend local o `control-falso.js`. Nunca se instala la variante de producción en un equipo de pruebas.

**Estado:** ⏳ (el estado oficial va en `docs/ESTADO.md`)

## Lo que dice el backend
Fuentes: `routes/estado.js`, `routes/auth.js`, `routes/mi.js`, `routes/kiosco.js`, `middleware/auth.js`, `utils/prueba.js`, `routes/jornada.js`.

| Punto | Lo que hace hoy | Qué implica para la beta y la revisión |
|---|---|---|
| `ABIERTO` (`routes/estado.js`) | Solo decide si la **página** de `control.avantcode.mx` muestra «Muy pronto». `/auth/entrar` no lo revisa | La API ya acepta cuentas aunque `ABIERTO` ≠ 1. C7 no necesita «saltarse» `ABIERTO`: necesita una empresa demo estable en producción |
| Prueba gratis (`utils/prueba.js`) | Con `prueba_vence` vencido, todo da 403 `PRUEBA_TERMINADA` con el texto «…El dueño puede contratarlo desde Mi AvantCode (mi.avantcode.mx)» | La empresa demo debe ir **sin** `prueba_vence`. La app hoy muestra ese texto del servidor: invita a contratar fuera de la app (riesgo 3.1.1, ver Riesgos) |
| Suspensión | 403 `EMPRESA_SUSPENDIDA` con `contacto@avantcode.mx` | Sin cambio |
| Dos pasos | `/auth/dos-pasos` si la persona lo activó | La cuenta demo va **sin** dos pasos (el revisor no tiene el autenticador) |
| Marcar fuera de zona (`/jornada/marcar`) | Se acepta y se marca «fuera de zona» (aviso a quien administra) | El revisor en otro país puede marcar. Antes del primer marcaje sale el aviso de ubicación (`AVISO_UBICACION`) y hay que aceptarlo |
| `metodo_marcaje` | `SOLO_KIOSCO` / `SOLO_APP` bloquean un camino | La empresa demo permite los dos |
| Kiosco (`/kiosco/activar`) | Código de 8 caracteres, **un solo uso**, vence en 24 h | El revisor no puede activar el kiosco sin ayuda. Ver C10 |
| Alta de cuentas | Solo quien administra la empresa da de alta personas (panel web); la prueba nace en Mi AvantCode (`POST /mi/prueba`) | La app **no crea cuentas**: Apple 5.1.1(v) y la regla de borrado de cuenta de Play no obligan a borrar desde la app, pero conviene un camino (P23) |
| `/app-config` (C6) | `version_minima` por omisión `"0.0.0"` | Se queda así en la beta; sirve para forzar la actualización si un build sale mal |

Cambios que se piden (se escriben en `backend-changes/control.md` **antes** de programarlos): C7 (precisado), C10 y C11, abajo en «Decisiones del usuario».

### Revisión de tiendas: problema y propuesta (2026-12-14)
**Problema.** Antes de publicar, una persona de Apple y otra de Google instalan el build de producción y lo prueban sin ayuda. Con Control hay tres obstáculos:
1. **No pueden entrar.** La app no crea cuentas: las da de alta cada empresa desde el panel. Una cuenta cualquiera tampoco sirve: con dos pasos, el revisor no tiene el autenticador, y con la prueba vencida todo da 403. Las tiendas rechazan una app que no se puede probar (Apple 2.1, Play «Acceso a la app»).
2. **No pueden probar el kiosco.** El código de activación es de un uso y vence en 24 h (`routes/kiosco.js`, `/activar`). Un código que se manda en las notas se gasta con el primer revisor o vence antes de que lo usen.
3. **Un texto puede causar rechazo.** `PRUEBA_TERMINADA` dice «El dueño puede contratarlo desde Mi AvantCode (mi.avantcode.mx)», y Apple rechaza apps que mandan a pagar fuera de la tienda (3.1.1).

Además, si dos revisores comparten la cuenta, uno puede dejar fuera al otro: cambiando la contraseña, activando dos pasos o llenándola de marcajes.

**Propuesta** (contrato en `backend-changes/control.md`, «Propuesta SP-06»; **por aprobar**):
| # | Qué | Cómo |
|---|---|---|
| C7 | Empresa de revisión en producción | Se identifica con `EMPRESA_REVISION_ID`, sin columna nueva. El script `scripts/empresa-revision.js` la crea y la reinicia cada noche con datos ficticios y dos cuentas (empleado y administrador), sin dos pasos ni vencimiento. Candados 403 `CUENTA_REVISION` para contraseña, correo, dos pasos, bajas y suspensión |
| C10 | Kiosco de revisión | `KIOSCO_REVISION_CODIGO`, solo para esa empresa: cada activación crea un kiosco nuevo y el código no se gasta. El reinicio los revoca |
| C11 | Texto de prueba vencida (opcional) | Si la petición viene de la app, sin invitación a contratar. Solo si Apple lo pide: la app pone su propio texto (A4) |

**Impacto en lo actual:** ninguno para las empresas reales ni para la web. Todo se enciende con variables de entorno y solo toca la empresa de revisión; sin las variables, el backend se comporta como hoy.

**Alternativas más simples:** crear la empresa a mano desde el panel y revisarla antes de cada envío, y mandar un video del kiosco en lugar de C10. Son más baratas, pero dependen de que alguien la mantenga y se rompen más fácil.

## Decisiones
| Decisión | Por qué |
|---|---|
| **Versión `1.0.0` desde la primera beta**; build (`versionCode` / `CURRENT_PROJECT_VERSION`) entero que solo sube, en un solo lugar por plataforma. Se confirma en P24 | Un build de TestFlight o de prueba interna se promueve a producción tal cual; no hay que recompilar para publicar |
| **Llave de subida de Android fuera del repo** (por ejemplo `~/.avantcode/firmas/`), con contraseña en el gestor de contraseñas del usuario. Gradle la lee de un `keystore.properties` ignorado o de variables de entorno; sin ellas, el release sale sin firmar (no falla) | El repo es **público**. Play App Signing guarda la llave final; la de subida se puede reemplazar si se pierde |
| **Firma de iOS automática** con el Team ID (P4). Sin certificados ni perfiles en git | Es lo más simple para un solo desarrollador; se pasa a manual solo si el CI llega a subir builds |
| **Probar el build optimizado solo con backend local:** Android `localRelease` (R8, firmado con la llave de depuración) e iOS con una configuración nueva de release local (por ejemplo `LocalRelease` + esquema «Control Local Release») | R8 y la optimización de Swift / Kotlin release pueden romper cosas que el build de depuración no muestra, y la regla «nunca producción» prohíbe instalar `prodRelease` / Release para probar |
| **Privacidad mínima:** sin rastreo, sin anuncios, sin analítica. Lo que se declara sale de la tabla «Datos que recoge la app» | Etiquetas de Apple, Seguridad de los datos de Play y `PrivacyInfo.xcprivacy` deben decir lo mismo |
| **Credenciales de la cuenta demo solo en App Store Connect y Play Console**, nunca en git ni en los docs | Regla de secretos del proyecto |
| **Capturas de tienda desde la variante local** con Empresa Demo (`sembrar-empresa.js` o `control-falso.js`) | Solo datos ficticios. Además, `FLAG_SECURE` deja negras las capturas del release |
| **La publicación no espera el push** (salvo que el usuario diga otra cosa en P10). Avisos funciona sin push | P10 y C5 dependen de terceros; no deben frenar la beta |

Las que sigan vigentes al cerrar el subplan se pasan a `docs/ARQUITECTURA.md`.

## Datos que recoge la app (base para las tres declaraciones)
| Dato | Cuándo | ¿Se envía? | Ligado a la persona | Para qué |
|---|---|---|---|---|
| Ubicación precisa (lat, lng, precisión) | Solo al marcar, en primer plano. Nunca en segundo plano | Sí (`/jornada/marcar`; en la cola sin conexión hasta 72 h, cifrada en `AlmacenSeguro`) | Sí | Funcionalidad de la app (registro de jornada, zona) |
| «Ubicación simulada» (GPS falso) | Al marcar | Sí, solo cuando se detecta | Sí | Prevención de fraude / seguridad |
| Hora del teléfono (`hora_dispositivo`) | Marcaje sin conexión | Sí | Sí | Funcionalidad |
| Nombre, correo, número de empleado, rol | Al entrar (vienen del servidor; los dio la empresa) | Ya los tiene el servidor | Sí | Funcionalidad, cuenta |
| Texto de una corrección (motivo) | Al pedir corrección | Sí | Sí | Funcionalidad («otro contenido del usuario») |
| PIN del kiosco | Lo define la persona en Perfil | Sí (`/cuenta/pin`) | Sí | Autenticación en el kiosco |
| Token push | Al iniciar sesión, **cuando exista P10** | Sí (`/dispositivos-push`) | Sí | Funcionalidad (avisos) |
| Biometría (Face ID / huella) | Al desbloquear | **No**: la evalúa el sistema; la app solo recibe sí/no | — | No se declara como dato recogido |
| Cámara (QR del kiosco) | Al escanear | Solo el texto del QR | Sí (va con el marcaje) | Funcionalidad. Android usa el lector de Google Play Services, sin permiso de cámara |
| Datos de fallas | Solo si se aprueba P19 | Sí, al proveedor elegido | Según configuración | Diagnóstico |

No se recogen: identificador de publicidad, `identifierForVendor` / `ANDROID_ID`, contactos, fotos, historial de navegación ni analítica.

### Borrador · Etiquetas de privacidad de la App Store
- **Rastreo:** No.
- **Datos ligados a la persona** (todos para «Funcionalidad de la app», ninguno para rastreo):
  - Ubicación → Ubicación precisa.
  - Información de contacto → Nombre, Correo electrónico.
  - Identificadores → ID de usuario (número de empleado / id de cuenta).
  - Contenido del usuario → Otro contenido del usuario (motivo de corrección).
  - Identificadores → ID del dispositivo (token push), **solo cuando entre P10**. Confirmar en P10 si Apple lo considera así; en la duda se declara.
  - Diagnóstico → Datos de fallas, **solo si se aprueba P19**.

### Borrador · Seguridad de los datos de Google Play
- Datos cifrados en tránsito: **Sí** (solo HTTPS en prod, `cleartextTrafficPermitted="false"`).
- Se comparten con terceros: **No** (FCM / proveedor de fallas son proveedores de servicio, no «compartir»).
- La persona puede pedir que se borren sus datos: según P23.
- Recogidos: Ubicación precisa (funcionalidad, prevención de fraude); Información personal → Nombre, Correo, ID de usuario; Mensajes / otro contenido → otro contenido generado por el usuario; ID de dispositivo u otros (token push, si P10); Fallas (si P19). Todos obligatorios para usar la app salvo el token push.

### Borrador · `PrivacyInfo.xcprivacy` (iOS)
- `NSPrivacyTracking`: `false`; `NSPrivacyTrackingDomains`: vacío.
- `NSPrivacyCollectedDataTypes`: los mismos tipos de las etiquetas (ubicación precisa, nombre, correo, id de usuario, otro contenido; después token push y fallas).
- `NSPrivacyAccessedAPITypes`:
  - `NSPrivacyAccessedAPICategoryUserDefaults` con razón `CA92.1` (`Preferencias` usa `NSUserDefaults` vía `multiplatform-settings`).
  - Las demás categorías (marca de tiempo de archivos, tiempo desde el arranque, espacio en disco) se deciden **revisando el binario** del archivo de release (`nm` sobre la app con `ControlKit`, y el «Privacy Report» del Organizer de Xcode), porque el runtime de Kotlin/Native o Ktor podría usarlas. No se agregan razones a ciegas.

## Checklist

Orden por dependencia: A no espera a nadie; B espera cuentas; C es la beta; D la publicación.

### A · Lo que se puede hacer ya, sin cuentas
**A1 · Build de release y versión**
- [x] `versionName` / `MARKETING_VERSION` `1.0.0` (recomendación de P24, aplicada 2026-12-15; se cambia en un solo lugar si P24 dice otra cosa) → y build entero en un solo lugar por plataforma.
- [x] Android: `signingConfigs` de subida que lee `keystore.properties` (ignorado) o variables de entorno; solo para `prodRelease`. Sin datos, construye sin firmar.
- [ ] Generar la llave de subida (la hace el usuario o Claude con el usuario presente; P25). Guardar respaldo y contraseña fuera del repo. `keystore.properties` ya está en `.gitignore`.
- [x] `isShrinkResources = true` en release; conservar `mapping.txt` de cada versión (se sube a Play).
- [x] `localRelease` se queda como la variante para probar R8 (firmada con la llave de depuración).
- [x] iOS: configuración de release local (`LocalRelease`, bundle `.local`, `KOTLIN_FRAMEWORK_BUILD_TYPE: release`) y esquema «Control Local Release». Regenerar con `xcodegen`.
- [ ] `./gradlew :apps:control:androidApp:bundleProdRelease` produce un AAB (firmado si hay llave). **Solo se construye; no se instala.**

**A2 · R8 y build optimizado**
- [x] `installLocalRelease` en el emulador contra el backend local (2026-12-15; biometría no, el emulador no tiene huella): entrar, dos pasos, Hoy (GPS), cola sin conexión, Registros y corrección, Avisos, Perfil, PIN, biometría, kiosco, `/app-config`. Agregar reglas a `proguard-rules.pro` solo para lo que falle (serialización, Koin, Ktor).
- [x] iOS «Control Local Release» en el simulador (2026-12-15): las mismas pruebas; correr `FlujoEmpresaDemoUITests` con esa configuración.
- [x] CI: `assembleLocalRelease` + `bundleProdRelease` (R8) y un `xcodebuild build` Release para dispositivo sin firma (`CODE_SIGNING_ALLOWED=NO`, configuración Release) para atrapar errores que solo salen en release.

**A3 · Privacidad**
- [x] Crear `apps/control/iosApp/Control/PrivacyInfo.xcprivacy` (borrador de arriba) y agregarlo a `project.yml` como recurso.
- [x] Revisar el binario de release por APIs de razón requerida (simulador; repetir sobre el archivo de dispositivo al subir) y completar el manifiesto.
- [x] Enlace «Aviso de privacidad» también en Entrar y en Perfil (hoy solo está en Hoy, después de entrar), más «Términos y condiciones» (`avantcode.mx/legal/sistemas/terminos-y-condiciones`). Texto y URL en `shared`.
- [ ] P22: el usuario revisa que el aviso «Sistemas» de `avantcode.mx` nombre la app y cubra la tabla «Datos que recoge la app».
- [ ] P23: camino para pedir la baja de la cuenta (si se aprueba).

**A4 · Textos de permisos y avisos (revisión, ya existen)**
- [x] iOS: `NSLocationWhenInUseUsageDescription`, `NSCameraUsageDescription`, `NSFaceIDUsageDescription` presentes y en español.
- [x] Android: solo `ACCESS_FINE/COARSE_LOCATION` (primer plano), `INTERNET`, `ACCESS_NETWORK_STATE`. Sin cámara (lector de Play Services) ni ubicación en segundo plano. `USE_BIOMETRIC` lo agrega `androidx.biometric`.
- [ ] Revisar qué pasa si la persona elige «ubicación aproximada» (iOS 14+ y Android 12+): el marcaje debe seguir funcionando o explicarlo. Si iOS necesita precisión temporal, agregar `NSLocationTemporaryUsageDescriptionDictionary`.
- [x] Texto propio en la app para `PRUEBA_TERMINADA` y `EMPRESA_SUSPENDIDA`, sin invitar a contratar ni mencionar precios (la UI decide el texto). Revisar también `AVISOS_CANALES_SIN_CORREO` («desde el plan Base»). Ver riesgo 3.1.
- [x] P21: nombre bajo el ícono igual en las dos plataformas: «Control» (2026-12-27).

**A5 · Fichas y capturas (en texto, listas para pegar)**
- [x] Archivo de fichas en `docs/tienda/control.md` (borrador; faltan P20–P22): nombre (30), subtítulo (30), texto promocional (170), descripción (4000), palabras clave (100), descripción corta de Play (80), categoría (P21), URL de soporte, URL de marketing, URL de privacidad, correo de contacto, clasificación por edad, novedades de la versión.
- [x] Notas para revisión, borrador en `docs/tienda/control.md` (Apple «App Review Information» y Play «Acceso a la app»): qué es la app (B2B, cuentas que da la empresa), pasos con la cuenta demo, que el revisor puede marcar fuera de zona, cómo probar el kiosco (C10 o video), que la ubicación es solo al marcar. **Sin** credenciales en el archivo: van solo en las consolas.
- [ ] Capturas con Empresa Demo, variante local, barra de estado limpia (`simctl status_bar override` / modo demo de Android):
  - iOS: iPhone 6.9" (1320×2868); iPad 13" solo si P20 incluye iPad.
  - Android: al menos 4 de teléfono, imagen destacada 1024×500, ícono 512×512 (sale de `scripts/iconos/`).
  - Pantallas: Entrar, Hoy (marcar con zona), Registros, Avisos, Perfil (biometría / PIN), Kiosco.
- [ ] Video corto del kiosco para la revisión (si C10 no se aprueba).
- [ ] Cuestionario de clasificación de contenido (IARC / Apple): sin contenido sensible, audiencia 18+ (trabajo), sin anuncios.

**A6 · Cuenta demo y backend (contrato primero)**
- [ ] Escribir C7 precisado, C10 y C11 en `backend-changes/control.md`; el usuario aprueba.
- [ ] Programar en la rama del backend y probar con el backend local; script para sembrar / reiniciar la empresa demo con datos ficticios.
- [ ] Registrar en ESTADO los pendientes nuevos (P17–P26) cuando el usuario los acepte.

**A7 · Ensayo de revisión (sin cuentas)**
- [ ] Recorrer el checklist de revisión de abajo con la cuenta demo **en el backend local** como si fuera el revisor.

### B · Lo que espera cuentas
**P4 · Apple Developer Program (organización)** — lo exacto que se necesita:
- Inscripción como organización con el D-U-N-S de la razón social; el usuario como Account Holder.
- **Team ID** (10 caracteres) → `DEVELOPMENT_TEAM` en `project.yml` (no es secreto).
- Registrar el bundle id `mx.avantcode.control` (y `mx.avantcode.control.local` para probar en el iPhone real, P9/P14, con el iPhone registrado por UDID).
- Crear la app en App Store Connect: nombre (P21), idioma principal español (México), SKU, bundle id.
- Acuerdo de apps gratuitas aceptado (no hace falta banca ni impuestos para una app gratis).
- Opcional, solo si el CI sube builds (P25): llave de la API de App Store Connect (Issuer ID, Key ID y `.p8`, como secretos fuera de git).
- Después: id de la App Store (liga de «Actualiza la app»), capacidades Push Notifications y Associated Domains.

Con P4:
- [ ] Archivar «Control» (Release), subir a App Store Connect y revisar el correo de validación (ITMS-91053 del manifiesto).
- [ ] TestFlight interno (equipo) para comprobar que el build instala y abre.
- [ ] P9 y P14 en el iPhone del usuario con «Control Local» firmado con perfil de desarrollo (el build de TestFlight apunta a producción, así que no sirve para probar con datos ficticios).
- [ ] TestFlight externo para la piloto (pasa por la revisión de beta: lleva la cuenta demo y las notas).
- [ ] Liga a la App Store en `ActualizarView`.

**P5 · Google Play Console (organización)** — lo exacto que se necesita:
- Cuenta de organización (pide D-U-N-S y verificación de identidad; pago único). Las cuentas de organización no tienen la regla de 12 testers × 14 días de las personales.
- Crear la app con el paquete `mx.avantcode.control` (**no se puede cambiar después**).
- Inscribirse en Play App Signing y subir el primer AAB firmado con la llave de subida.
- Completar: ficha, Seguridad de los datos, Acceso a la app (cuenta demo), clasificación de contenido, público objetivo, anuncios (no), URL de privacidad, categoría, contacto.
- Lista de testers (cuentas de Google de la piloto, P18) para la prueba interna.

Con P5:
- [ ] Subir el AAB a prueba interna; revisar el informe previo al lanzamiento.
- [ ] Copiar las huellas SHA-256 de la llave de firma de Play **y** de la llave de subida para B1.

**P10 · Firebase y APNs** (nada bloquea la beta):
- Proyecto de Firebase con las apps Android (`mx.avantcode.control`) e iOS; `google-services.json` y `GoogleService-Info.plist` **fuera de git** (ya en `.gitignore`).
- Llave de autenticación de APNs (`.p8`, Key ID, Team ID) subida a Firebase. Necesita P4.
- Dependencias nuevas (Firebase Messaging) → preguntar antes (regla del proyecto). Entitlement `aps-environment`.
- [ ] Token real en `ProveedorTokenPush` (Android / iOS), C5 en el backend, actualizar etiquetas de privacidad y Seguridad de los datos (token push).

**B1 · Enlaces de la app** (necesita P4 y P5):
- `apple-app-site-association` en `control.avantcode.mx/.well-known/` con `appID` `<TeamID>.mx.avantcode.control` y la ruta `/panel/marcar` (después, la de SSO).
- `assetlinks.json` con el paquete y las dos huellas SHA-256 (firma de Play y subida).
- [ ] Entitlement Associated Domains `applinks:control.avantcode.mx` en iOS; el `intent-filter` con `autoVerify` de Android ya está.
- [ ] Probar el QR con la cámara normal en teléfonos reales.

### C · Beta con la empresa piloto
- [ ] P18 decidido (empresa, personas, equipos, quién coordina).
- [ ] La piloto entra con sus cuentas reales en producción (ellas sí; nosotros nunca ponemos sus datos en docs ni capturas).
- [ ] Canal para reportar fallas (correo o formulario; TestFlight ya trae comentarios con captura).
- [ ] Revisión semanal: fallas (P19), marcajes «en revisión», tiempos de la cola sin conexión, opiniones del kiosco.
- [ ] Criterio de salida: 2 semanas, sin fallas que bloqueen marcar, P9 y P14 cerrados.

### D · Publicación
- [ ] Enviar a revisión en las dos tiendas con el mismo build de la beta (1.0.0).
- [ ] Play: producción con despliegue gradual (por ejemplo 20 % → 100 %).
- [ ] App Store: liberación manual después de la aprobación.
- [ ] `/app-config` se queda en `0.0.0`; se sube solo si un build sale mal.
- [ ] Documentar en el README «Cómo publicar una versión» y pasar las decisiones vigentes a ARQUITECTURA.

## Checklist de revisión de Apple y Google
- [ ] La cuenta demo entra sin dos pasos, sin contraseña temporal y sin prueba vencida.
- [ ] El revisor puede: marcar con GPS (fuera de zona se acepta), ver Registros y pedir una corrección, ver Avisos, cambiar PIN y activar biometría.
- [ ] El kiosco se puede probar (C10) o hay un video en las notas.
- [ ] Los permisos se piden **en el momento de usarlos** (ubicación al marcar, cámara al escanear), con texto propio antes del diálogo del sistema, y negar no rompe la app.
- [ ] Ubicación solo en primer plano; nada en segundo plano (no hace falta la declaración de Play de ubicación en segundo plano).
- [ ] Aviso de privacidad visible antes de entrar y dentro de la app; la URL abre sin sesión.
- [ ] Nada en la app invita a contratar, muestra precios ni enlaza a pagar.
- [ ] Borrar cuenta: o existe el camino (P23) o la nota explica que las cuentas las crea y da de baja la empresa.
- [ ] Sin pantallas vacías ni textos de prueba («Local», «demo», datos de `@ejemplo.mx` en la ficha).
- [ ] `ITSAppUsesNonExemptEncryption = false` (solo HTTPS) ✅ ya está.
- [ ] El manifiesto de privacidad pasa la validación de la subida.
- [ ] Apple: funciona en el iPhone más chico y con letra grande (ya auditado en SP-05); iPad según P20.

## Riesgos de revisión de tiendas
| Riesgo | Regla | Mitigación |
|---|---|---|
| La app no sirve sin una cuenta que da la empresa | Apple 2.1 (información completa) y 5.1.1; Play «Acceso a la app» | Cuenta demo estable en producción (C7) con datos ficticios, sin dos pasos ni vencimiento; notas que explican que es una app B2B para personal de empresas clientes |
| El revisor no puede probar el kiosco (código de un uso, 24 h) | Apple 2.1 | C10: código de kiosco demo que no se consume (solo la empresa demo), o video del kiosco en las notas |
| Ubicación: el revisor pregunta por qué se pide y si se rastrea | Apple 5.1.1 / 5.1.2; Play política de ubicación | Solo «cuando se usa la app», solo al marcar, texto claro (ya está), aviso de ubicación del backend antes del primer marcaje, aviso de privacidad que lo dice; nada en segundo plano |
| Detectar GPS falso y mandarlo al empleador | Apple 5.1.1; Play «Seguridad de los datos» | Declararlo como «prevención de fraude» y mencionarlo en el aviso de privacidad (P22) |
| Texto de `PRUEBA_TERMINADA` invita a contratar en `mi.avantcode.mx` | Apple 3.1.1 / 3.1.3 | Texto propio en la app sin llamado a comprar. Si Apple pregunta: es servicio empresarial que se vende a organizaciones (3.1.3(c)) |
| Borrar cuenta | Apple 5.1.1(v); Play (requisito de URL de borrado si la app crea cuentas) | La app no crea cuentas. Aun así, P23: «Pedir la baja de mi cuenta» en Perfil que explica que lo resuelve la empresa y deja escribir a AvantCode; responder en las notas |
| Kiosco: la app «se adueña» del equipo | Apple 2.5 / 4; Play | No se fuerza nada: se recomienda *Acceso guiado* / *Fijar app* del sistema, la salida es mantener presionada la marca. Explicarlo en las notas |
| Biometría | Apple 5.1.1 | Solo `LocalAuthentication` / `BiometricPrompt`; la app no recibe datos biométricos. Texto de Face ID presente |
| Funcionalidad mínima / «solo una web» | Apple 4.2 | Ya mitigado por diseño: GPS, cámara, biometría, cola sin conexión, kiosco nativo |
| Manifiesto de privacidad incompleto | Apple ITMS-91053 (rechazo en la subida) | A3: manifiesto + revisión del binario antes de subir |
| iPad: la app de iPhone en iPad se ve en modo compatibilidad | Apple 2.4.1 (si se declara iPad) | P20. Si no se incluye iPad, el kiosco en iPad funciona igual pero en modo compatibilidad; se dice en la ficha que el kiosco es para teléfono / tableta Android |

## Decisiones del usuario (pendientes nuevos)
Se pasan a `docs/ESTADO.md` cuando el usuario los acepte.

| # | Decisión | Recomendación |
|---|---|---|
| P17 | Distribución en iOS: App Store pública, app «no listada» (solo con enlace) o Custom App por Apple Business Manager | Pública: las personas la buscan por nombre y no hace falta que cada empresa use Business Manager |
| P18 | Empresa piloto: cuál, cuántas personas, qué equipos (iPhone / Android / tableta kiosco), quién coordina y desde cuándo | 5–15 personas, al menos un iPhone, un Android y una tableta como kiosco |
| P19 | Reporte de fallas en la beta: Sentry KMP, Firebase Crashlytics o ninguno (es una dependencia nueva y se declara en privacidad) | Sentry KMP (muestra las fallas de Kotlin también en iOS); si no, al menos las métricas de fallas de las consolas |
| P20 | ¿iPad en la versión 1? (`TARGETED_DEVICE_FAMILY` hoy es solo iPhone, orientación vertical) | Solo si la piloto usa iPad como kiosco; si no, en 1.1 |
| P21 | Ficha: nombre en tienda, nombre bajo el ícono (hoy «Control» en iOS y «AvantCode Control» en Android), subtítulo, categoría (Negocios o Productividad) | «AvantCode Control» en tienda; mismo nombre bajo el ícono en las dos (si cabe); categoría Negocios |
| P22 | Aviso de privacidad y términos: revisar que el aviso «Sistemas» de `avantcode.mx` (está en la base de datos del sistema interno) nombre la app y cubra ubicación al marcar, GPS falso, hora del teléfono, token push, biometría local y kiosco; confirmar responsable y contacto para derechos ARCO | Una sección «Apps móviles» dentro del mismo aviso, con la misma URL |
| P23 | ¿«Pedir la baja de mi cuenta» en Perfil? (correo a AvantCode o aviso de que lo resuelve la empresa) | Sí, informativo: evita discusiones de 5.1.1(v) y sirve para Play |
| P24 | Versionado: `1.0.0` desde la beta y build entero manual (o del número de ejecución del CI) | `1.0.0` y build manual hasta que exista CI de release |
| P25 | Firma: dónde vive la llave de subida y su respaldo; ¿el CI firma y sube? (el repo es público; con P13 sin decidir) | Firmar y subir desde la Mac en la beta; CI de release solo manual (`workflow_dispatch`) y después de P13 |
| P26 | Cuenta demo: qué roles ve el revisor (empleado; ¿también administrador?) y si se reinician los datos cada noche | Una cuenta de empleado (y una de administrador por si piden ver correcciones), datos que se reinician a diario |

**Backend** (se escriben en `backend-changes/control.md` antes de programar):
| # | Cambio | Por qué |
|---|---|---|
| C7 (precisado) | Empresa demo de revisión **en producción**: sin `prueba_vence`, sin dos pasos, `metodo_marcaje` que permite app y kiosco, sucursal con zona, avisos de ubicación pendientes de aceptar, datos ficticios y un script que la reinicia. `ABIERTO` no hace falta tocarlo (la API no lo revisa) | Apple / Google necesitan entrar sin ayuda |
| C10 | Código de activación de kiosco reutilizable solo para la empresa demo (no se consume ni vence), o se descarta y se manda video | Que el revisor pruebe el kiosco |
| C11 | (Opcional, si la app no basta) quitar del texto de `PRUEBA_TERMINADA` la invitación a contratar cuando la petición viene de la app | Apple 3.1.1. La app ya puede poner su propio texto; este cambio solo es respaldo |

## Pendientes (bloqueados)
| Qué | Espera |
|---|---|
| TestFlight, archivo firmado, iPhone real con build firmado | P4 |
| Prueba interna de Play, huella SHA-256 de Play | P5 |
| Push real | P10 + C5 |
| QR con la cámara normal abre la app | B1 (P4 + P5) |
| Liga a la App Store en «Actualiza la app» | P4 |
| Beta con personas reales | P18 + P4 / P5 |
| Cuenta demo en producción | C7 aprobado + backend desplegado |

## Hallazgos
Estado del proyecto al planear (2026-12-12):
- **No hay `PrivacyInfo.xcprivacy`.** La app usa `NSUserDefaults` (`core/storage/.../Preferencias.ios.kt` con `multiplatform-settings`): sin manifiesto, App Store Connect rechaza la subida (ITMS-91053).
- **Android no tiene firma de release** ni llave de subida; `versionCode = 1` y `versionName = "0.1.0"` fijos en `apps/control/androidApp/build.gradle.kts`. iOS: `MARKETING_VERSION 0.1.0` / `CURRENT_PROJECT_VERSION 1` en `project.yml`.
- **R8 está activo en release** (`AndroidAppConventionPlugin`, `isMinifyEnabled = true`) pero nunca se ha probado: el CI solo hace `assembleDebug`, y `proguard-rules.pro` tiene una sola línea. `isShrinkResources` no está.
- **iOS sin equipo ni entitlements:** no hay `DEVELOPMENT_TEAM` ni archivo `.entitlements` (push y Associated Domains llegan con P4 / P10). La configuración `Local` es de depuración: hoy no hay forma de probar un build optimizado de iOS sin apuntar a producción.
- **CI sin release:** no se compila ni Android release ni iOS Release / archive; un error que solo salga optimizado no se ve hasta subir.
- **`PRUEBA_TERMINADA`:** la app muestra el texto del servidor, que invita a contratar en `mi.avantcode.mx` (riesgo Apple 3.1.1).
- **Aviso de privacidad** solo se ve en Hoy (después de entrar); no está en Entrar ni en Perfil, y no hay enlace a Términos. La URL (`avantcode.mx/legal/sistemas/aviso-de-privacidad`) es el aviso general de «Sistemas», guardado en la base de datos del sistema interno: no se pudo comprobar desde el código que mencione la app.
- **Nombre distinto:** iOS muestra «Control» bajo el ícono; Android «AvantCode Control».
- **Solo iPhone y vertical** (`TARGETED_DEVICE_FAMILY: "1"`): el kiosco en iPad corre en modo compatibilidad.
- **`ABIERTO` no afecta a la API** (solo a `routes/estado.js`): la descripción de C7 «accesible aunque `ABIERTO` ≠ 1» ya se cumple; lo que falta es la empresa demo.
- **Kiosco:** los códigos de activación son de un uso y vencen en 24 h; el revisor no puede activarlo solo.
- **Sin borrado de cuenta** en la app (no es obligatorio porque no crea cuentas; P23).
- **Sin reporte de fallas** (ARQUITECTURA lo deja «por decidir antes de la beta»: P19).
- Bien y sin cambios: textos de ubicación, cámara y Face ID presentes; Android sin permiso de cámara ni ubicación en segundo plano; `allowBackup="false"`; HTTPS obligatorio en prod; `ITSAppUsesNonExemptEncryption = false`; `FLAG_SECURE` en release (por eso las capturas de tienda salen de la variante local); secretos de firma y Firebase ya en `.gitignore`.

## Registro
- **2026-12-12** · Se planea el subplan: revisión del estado de build, firma, privacidad, CI y backend (cuenta demo, kiosco, prueba gratis).
- **2026-12-14** · Problema y propuesta de la revisión de tiendas (C7, C10, C11) escritos aquí y en `backend-changes/control.md`; documento de cambios al backend para el usuario.
- **2026-12-15** · Análisis del camino a la beta (en `ESTADO.md`): para la beta basta una empresa de revisión hecha a mano; C7/C10 pasan a la publicación. Bloque A empezado: versión 1.0.0, firma de subida de Android, `isShrinkResources`, `LocalRelease` y esquema «Control Local Release» en iOS, `PrivacyInfo.xcprivacy`, CI de release, fichas y notas. Ubicación aproximada: la app no se rompe (manda la lectura con su precisión y el servidor la marca fuera de zona si cae lejos); falta explicarlo en pantalla, no bloquea.
- **2026-12-15** · Prueba de R8 en Android (`localRelease`, backend local, emulador API 37): entrar, dos pasos, aviso de ubicación, marcar con GPS, cola sin conexión (se guarda y se envía «en revisión»), Registros, corrección, Avisos, Perfil, PIN, enlaces legales, activar kiosco y marcar con número + PIN. **Falla encontrada y corregida:** el lector de QR tronaba (NPE en `GmsBarcodeScanning.getClient`) porque R8 quitaba el constructor vacío de los `ComponentRegistrar` de ML Kit; regla nueva en `proguard-rules.pro`. `bundleProdRelease` produce el AAB (8.2 MB, sin firmar). 159 pruebas del compartido en verde. Textos propios de prueba terminada / empresa suspendida, «plan Base» quitado y enlaces legales en Entrar y Perfil (Android e iOS). Por revisar: en el árbol de accesibilidad los campos de contraseña y PIN muestran el texto escrito; confirmar con TalkBack que se lee como contraseña.
- **2026-12-15** · iOS «Control Local Release» (framework de Kotlin en release): compila sin errores ni advertencias nuevas; `FlujoEmpresaDemoUITests` 3 de 4 en verde (dos pasos, corrección aprobada, kiosco). `testMarcajesRechazados` falla porque busca en Hoy un rechazado sembrado el 12 de diciembre: es un problema de los datos de prueba, no del release. Binario revisado con `nm`/`strings`: de las APIs de razón requerida solo aparece `NSUserDefaults` (ya declarado, `CA92.1`). El manifiesto viaja en el `.app`.
- **2026-12-27** · TalkBack ya no lee la contraseña ni el PIN ocultos en Android. Nombre bajo el ícono «Control» en las dos plataformas (P21). P16 escrito como C13 en `backend-changes/control.md`, por aprobar.
- **2026-12-29** · Pruebas de iOS tras el cambio de TalkBack: compartidas 254 y `FlujoEmpresaDemoUITests` 4/4, después de renovar el historial ficticio y arreglar el foco en la prueba.
