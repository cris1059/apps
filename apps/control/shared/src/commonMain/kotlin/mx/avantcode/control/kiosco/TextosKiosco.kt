package mx.avantcode.control.kiosco

/*
  Textos del modo kiosco y de «Actualiza la app»: una sola vez para Android e iOS.
  Desde Swift: `TextosKioscoKt.KIOSCO_…` / `TextosKioscoKt.kioscoSaludo(persona:)`.
*/

// Activación
const val KIOSCO_TITULO_ACTIVAR = "Activar este kiosco"
const val KIOSCO_SUBTITULO_ACTIVAR =
    "Escribe el código que te dio quien administra AvantCode Control en «Kioscos y dispositivos». Vale 24 horas y una sola vez."
const val KIOSCO_ETIQUETA_CODIGO = "Código de activación"
const val KIOSCO_BOTON_ACTIVAR = "Activar"
const val KIOSCO_BOTON_VOLVER_SESION = "Volver a iniciar sesión"
const val KIOSCO_NOTA_ACTIVAR =
    "En modo kiosco este equipo queda en la sucursal: cada persona marca con su número de empleado y su PIN, o escanea el QR con su celular."

// Salida del modo kiosco
const val KIOSCO_SALIR_ACCION = "Salir del modo kiosco"
const val KIOSCO_SALIR_TITULO = "¿Sacar este equipo del modo kiosco?"
const val KIOSCO_SALIR_MENSAJE =
    "Se borra la llave de este kiosco. Para volver a usarlo como kiosco vas a necesitar un código nuevo de «Kioscos y dispositivos»."
const val KIOSCO_SALIR_PISTA = "Mantén presionado para salir del modo kiosco"
const val KIOSCO_CANCELAR = "Cancelar"

// Pantalla de la sucursal
const val KIOSCO_CARGANDO = "Cargando…"
const val KIOSCO_ETIQUETA_NUMERO = "Tu número de empleado"
const val KIOSCO_ETIQUETA_PIN = "Tu PIN"
const val KIOSCO_VACIO = "vacío"
const val KIOSCO_BOTON_CONTINUAR = "Continuar"
const val KIOSCO_BOTON_VOLVER = "Volver"
const val KIOSCO_BOTON_NO_SOY_YO = "No soy yo"
const val KIOSCO_BOTON_LISTO = "Listo"
const val KIOSCO_BOTON_BORRAR = "Borrar"
const val KIOSCO_JORNADA_TERMINADA =
    "Tu jornada de hoy ya terminó. Si marcaste tu salida por error, pide una corrección desde tu celular."
const val KIOSCO_AYUDA_PIN = "Tu PIN lo creas en la app › Perfil › PIN del kiosco, o en control.avantcode.mx › Mi cuenta."

// QR
const val KIOSCO_QR_DESCRIPCION = "Código QR temporal para marcar desde el celular"
const val KIOSCO_QR_AYUDA =
    "Desde tu celular: abre AvantCode Control › Hoy › Marcar con QR del kiosco y apunta a este código. Cambia cada 30 segundos."
const val KIOSCO_QR_SIN_CONEXION = "Sin conexión: usa tu número de empleado y tu PIN."

// Actualizar
const val ACTUALIZAR_TITULO = "Actualiza la app"
const val ACTUALIZAR_ABRIR_PLAY = "Abrir Google Play"
const val ACTUALIZAR_BUSCAR_APP_STORE = "Búscala en la App Store como «AvantCode Control»."

fun kioscoSaludo(persona: String?): String = "Hola, ${persona.orEmpty()}."

/** «Hora 14:05» (sin segundos) para el lector de pantalla. */
fun kioscoHoraDescripcion(hora: String, de24: Boolean = true): String =
    "Hora ${mx.avantcode.control.jornada.formatoHora(hora.take(5), de24)}"

/** El PIN no se lee punto por punto: solo cuántos dígitos van. */
fun kioscoPinDescripcion(digitos: Int): String =
    if (digitos < 4) "PIN, $digitos de 4 dígitos" else "PIN, $digitos dígitos"

fun kioscoNumeroDescripcion(numero: String): String = "$KIOSCO_ETIQUETA_NUMERO: ${numero.ifEmpty { KIOSCO_VACIO }}"
