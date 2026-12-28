# Fichas de tienda · AvantCode Control

Borrador listo para pegar en App Store Connect y Play Console (SP-06, A5). Los límites de caracteres van entre paréntesis. **Sin credenciales aquí:** la cuenta de revisión se escribe solo en las consolas.

Pendiente de decisión: nombre bajo el ícono y categoría (P21), URL de privacidad que nombre la app (P22), iPad (P20).

## Datos generales
| Campo | Valor |
|---|---|
| Nombre en tienda (30) | AvantCode Control |
| Subtítulo de Apple (30) | Registra tu jornada laboral |
| Categoría | Negocios (secundaria: Productividad) · P21 |
| Idioma principal | Español (México) |
| Precio | Gratis, sin compras dentro de la app |
| Clasificación por edad | 4+ en Apple / «Para todos» en IARC. Sin contenido sensible ni anuncios. Público objetivo en Play: 18 años o más (herramienta de trabajo) |
| URL de soporte | `https://control.avantcode.mx` (confirmar si hay una página de ayuda) |
| URL de marketing | `https://avantcode.mx` |
| URL de privacidad | `https://avantcode.mx/legal/sistemas/aviso-de-privacidad` (P22: debe nombrar la app) |
| Correo de contacto | `contacto@avantcode.mx` |
| Anuncios | No |
| Derechos de autor (Apple) | 2026 AvantCode |

## Texto promocional de Apple (170)
Marca tu entrada, descansos y salida en segundos, con la ubicación de tu sucursal o el código QR del kiosco. Funciona aunque te quedes sin señal.

## Descripción corta de Play (80)
Marca tu entrada y salida con GPS o QR, revisa tus horas y pide correcciones.

## Descripción (4000)
AvantCode Control es la app de registro de jornada para el personal de las empresas que usan AvantCode Control. Tu empresa te da de alta y tú entras con tu correo y contraseña.

**Marca en segundos**
- Entrada, inicio y fin de descanso y salida con un solo botón.
- La app guarda tu ubicación solo en el momento de marcar, nunca durante el día.
- Si tu sucursal tiene kiosco, escanea su código QR y listo.
- ¿Sin señal? El marcaje se guarda en el teléfono y se envía solo cuando vuelve la conexión.

**Tus registros, claros**
- Consulta tus días y horas trabajadas.
- Pide una corrección si olvidaste marcar o algo salió mal, y sigue su estado.

**Avisos**
- Entérate cuando revisan tus correcciones o hay novedades de tu empresa.

**Seguro**
- Desbloquea con Face ID o huella.
- Verificación en dos pasos si tu empresa la usa.

**Modo kiosco**
- Convierte una tableta o un teléfono en el kiosco de tu sucursal: muestra un código QR que cambia solo, y las personas marcan con su PIN o escaneándolo.

AvantCode Control es una herramienta para empresas: necesitas una cuenta que te dé tu empresa.

## Palabras clave de Apple (100)
asistencia,checador,jornada,entrada,salida,horas,reloj checador,kiosco,personal,empleados,turnos

## Novedades de la versión 1.0.0
Primera versión de AvantCode Control para iPhone y Android.

## Notas para la revisión
Apple «App Review Information» y Play «Acceso a la app». Las credenciales van en el campo de usuario y contraseña de cada consola, nunca en este archivo.

> AvantCode Control is a B2B time-tracking app for employees of companies that subscribe to AvantCode Control. Accounts are created by each company's administrator from the web panel; the app does not offer sign-up, purchases or account creation.
>
> Demo account (credentials in the fields above): an employee of a fictitious company with sample data. No two-factor authentication.
>
> What to try:
> 1. Sign in. On "Hoy" (Today), tap the main button to clock in. The first time, the app shows the company's location notice and then the system location prompt. Location is used only at the moment of clocking in/out, in the foreground, never in the background. Clocking in outside the branch area is accepted and flagged for the administrator, so it works from any country.
> 2. "Registros" (Records): see the day and request a correction.
> 3. "Avisos" (Notifications) and "Perfil" (Profile): set a kiosk PIN and enable Face ID.
> 4. Kiosk mode: [C10 aprobado: activation code in the notes field / si no: see the attached video]. The kiosk shows a rotating QR code for employees to clock in. It does not lock the device; we recommend the system's Guided Access.
>
> Account deletion: accounts are created and removed by the employer company. [P23: si se aprueba, mencionar «Perfil → Pedir la baja de mi cuenta».]
>
> Contact: contacto@avantcode.mx

## Capturas (pendientes)
Variante local, Empresa Demo, barra de estado limpia. Pantallas: Entrar, Hoy (marcar con zona), Registros, Avisos, Perfil, Kiosco.
- iOS: iPhone 6.9" (1320×2868); iPad 13" solo si P20.
- Android: al menos 4 de teléfono, imagen destacada 1024×500 e ícono 512×512 (de `scripts/iconos/`).

## Cuestionario de contenido (IARC / Apple)
Violencia, sexo, lenguaje, drogas, apuestas, terror: ninguno. Sin contenido generado por usuarios visible para otros, sin chat, sin compras, sin anuncios. Comparte la ubicación del usuario con su empresa (se declara).
