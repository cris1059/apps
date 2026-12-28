package mx.avantcode.control.jornada

/*
  Textos de la pestaña Hoy que ven las dos plataformas (Android: `HoyContenido`, iOS: `HoyView`).
  Los de la jornada en sí (aviso de ubicación, estados, lugar, turno) están en `TextosJornada.kt`.
*/

fun saludoHoy(nombre: String) = "Hola, $nombre"

/** Segunda línea del encabezado de Hoy, en gris: «Empresa Demo · Lunes, 15 de diciembre» (B1). */
fun lineaEmpresaFecha(empresa: String?, fecha: String): String =
    listOfNotNull(empresa?.trim()?.takeIf { it.isNotEmpty() }, fechaLarga(fecha).replaceFirstChar { it.uppercase() }).joinToString(" · ")

const val HOY_CARGANDO = "Cargando tu jornada…"
const val HOY_MARCANDO_CON_QR = "Marcando con el código QR del kiosco"
const val HOY_BOTON_CANCELAR_QR = "Cancelar QR"
const val HOY_BOTON_ACEPTO_AVISO = "Entendido, acepto"
const val HOY_BOTON_MARCAR_CON_QR = "Marcar con QR del kiosco"
const val HOY_BOTON_ABRIR_AJUSTES = "Abrir ajustes"

const val HOY_ETIQUETA_LUGAR = "Lugar"
const val HOY_ETIQUETA_TURNO = "Mi turno"
const val HOY_ETIQUETA_TIEMPO_TRABAJADO = "Tiempo hoy"
const val HOY_TITULO_UBICACION = "Tu lugar"

const val HOY_TITULO_REGISTROS = "Tus registros de hoy"
const val HOY_SIN_REGISTROS = "Todavía no hay registros."
const val HOY_NOTA_REGISTROS = "Cada registro guarda la hora y tu ubicación del momento."

/** Persona sin jornada: igual que la web (`MiJornada.jsx`), con texto propio para el dueño. */
const val HOY_SIN_JORNADA = "Tu empresa no te pidió registrar jornada. Si crees que es un error, avísale a quien administra."
const val HOY_SIN_JORNADA_DUENO =
    "Como dueño, no registras jornada. Si también quieres marcar tu entrada y tu salida, actívalo en Empleados › Jornada en la web."

fun notaJornadaTerminada(entrada: String, salida: String, de24: Boolean = true) =
    "Tu jornada de hoy quedó registrada (de ${formatoHora(entrada, de24)} a ${formatoHora(salida, de24)}). Mañana podrás registrar tu entrada. " +
        "Si marcaste tu salida por error, pide una corrección en Registros."

/** Permisos negados (lo muestran las dos plataformas con un botón «Abrir ajustes»). */
const val HOY_SIN_PERMISO_UBICACION =
    "Para marcar, AvantCode Control necesita tu ubicación. Actívala en los ajustes del teléfono, en AvantCode Control › Ubicación."
const val HOY_SIN_PERMISO_CAMARA =
    "Para leer el QR del kiosco, AvantCode Control necesita la cámara. Actívala en los ajustes del teléfono, en AvantCode Control › Cámara."
const val HOY_SIN_LECTOR_QR =
    "Este equipo no puede leer códigos QR con la cámara. Usa tu número y PIN en el kiosco, o marca con tu ubicación."
const val HOY_ERROR_LECTOR_QR =
    "No se pudo abrir el lector de QR. Revisa que Google Play Services esté actualizado o usa tu número y PIN en el kiosco."

/** Un QR o enlace del kiosco llegó antes de aceptar el aviso de ubicación. */
const val HOY_ACEPTA_AVISO_PRIMERO = "Antes de usar el código del kiosco, acepta el aviso de cómo se usa tu ubicación."

/** Lector de QR (iOS). */
const val HOY_TITULO_LECTOR_QR = "QR del kiosco"
const val HOY_INDICACION_LECTOR_QR = "Apunta al código que muestra la tableta de tu sucursal."
const val HOY_BOTON_CANCELAR_LECTOR = "Cancelar"
