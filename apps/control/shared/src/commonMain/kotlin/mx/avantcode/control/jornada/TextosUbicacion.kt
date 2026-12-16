package mx.avantcode.control.jornada

/*
  Textos de «Mi ubicación» en Hoy (C1) y del detalle de un marcaje (C3), iguales en las dos plataformas.
  Salen de `MiUbicacion.jsx` y `VerUbicacion.jsx` de la web.
*/

const val UBICACION_BUSCANDO = "Buscando tu ubicación…"
const val UBICACION_PRIVACIDAD = "Solo tú ves esta ubicación en tu pantalla. Se guarda únicamente cuando marcas."
const val UBICACION_SIN_PERMISO_MAPA = "Al marcar te pediremos tu ubicación para compararla con tu zona."
const val UBICACION_DE_VIAJE = "Estás de viaje: puedes marcar desde donde estés y se guarda tu ubicación."
const val UBICACION_SIN_SUCURSAL = "Aún no tienes sucursal asignada: al marcar se guarda tu ubicación, sin geocerca."

fun textoSinPuntoEnMapa(lugar: String) = "$lugar aún no tiene punto en el mapa: al marcar se guarda tu ubicación, sin geocerca."

fun textoDentroDeZona(lugar: String, distancia: Int) = "Estás dentro de $lugar (a $distancia m del punto)."

fun textoFueraDeZona(distancia: Int, lugar: String, radio: Int) =
    "Estás a $distancia m de $lugar: si marcas aquí, quedará fuera de tu zona (radio de $radio m)."

fun textoUbicacionAproximada(precision: String) =
    "Esta ubicación es aproximada ($precision): viene de la red, no del GPS. Revisa que la ubicación precisa esté activada."

fun textoUbicacionAunNoExacta(precision: String) =
    "Tu ubicación todavía no es exacta ($precision). Acércate a una ventana o sal al aire libre: con el GPS encendido se afina en unos segundos."

/** Confirmación antes de marcar fuera de zona (C1). */
const val UBICACION_TITULO_FUERA = "¿Marcar fuera de tu zona?"
const val UBICACION_BOTON_MARCAR_FUERA = "Marcar de todos modos"
const val UBICACION_BOTON_CANCELAR = "Cancelar"

fun textoAvisoFueraDeZona(distancia: Int, lugar: String, radio: Int) =
    "Estás a $distancia m de $lugar: quedará fuera de tu zona (radio de $radio m) y quien administra lo verá."

/** Lo que lee el lector de pantalla sobre el mapa de Hoy. */
fun etiquetaMapaMiUbicacion(conLectura: Boolean, geocerca: Geocerca?, distancia: Int?, fuera: Boolean): String {
    val nombre = geocerca?.nombre
    return when {
        !conLectura && geocerca != null -> "Mapa de ${nombre ?: "tu lugar"}, con una zona de ${geocerca.radioMetros} m"
        !conLectura -> "Mapa sin tu ubicación todavía"
        distancia != null && fuera -> "Mapa con tu ubicación: estás a $distancia m de ${nombre ?: "tu lugar"}, fuera de tu zona"
        distancia != null -> "Mapa con tu ubicación: estás a $distancia m de ${nombre ?: "tu lugar"}, dentro de tu zona"
        else -> "Mapa con tu ubicación actual"
    }
}

/** Detalle de un marcaje (C3). */
const val DETALLE_LUGAR = "Lugar"
const val DETALLE_ESTADO = "Estado"
const val DETALLE_DISTANCIA = "Distancia a tu zona"
/** P27: quien administra ve el marcaje de otra persona desde Equipo. */
const val DETALLE_DISTANCIA_OTRA = "Distancia a la zona"
const val DETALLE_COORDENADAS = "Coordenadas y precisión"
const val DETALLE_ABRIR_MAPAS = "Abrir en Mapas"
const val DETALLE_LISTO = "Listo"
const val DETALLE_SIN_UBICACION = "Este registro no guardó ubicación."
const val DETALLE_VER = "Ver detalle"

fun textoDistanciaDetalle(distancia: Int?, geocerca: Geocerca?): String = when {
    distancia == null -> "Sin geocerca para comparar"
    geocerca != null -> "$distancia m (radio de ${geocerca.radioMetros} m)"
    else -> "$distancia m"
}

fun textoDetalleAproximada(precision: Double?) =
    "La ubicación de este registro es aproximada${precision?.let { " (${textoPrecision(it)})" }.orEmpty()} y no se comparó con la geocerca."

/** Lo que lee el lector de pantalla sobre el mapa del detalle. */
/** [deOtraPersona]: lo ve quien administra desde Equipo (P27), sin «tu lugar» ni «tu zona». */
fun etiquetaMapaDetalle(distancia: Int?, geocerca: Geocerca?, estado: String, deOtraPersona: Boolean = false): String {
    val zona = when (estado) {
        "validado" -> ", dentro de la zona"
        "fuera_de_zona" -> ", fuera de la zona"
        else -> ""
    }
    return when {
        distancia != null && geocerca != null ->
            "Mapa del registro: a $distancia m de ${geocerca.nombre ?: if (deOtraPersona) "su lugar" else "tu lugar"}, radio de ${geocerca.radioMetros} m$zona"
        distancia != null -> "Mapa del registro: a $distancia m de ${if (deOtraPersona) "la zona" else "tu zona"}$zona"
        else -> "Mapa del registro"
    }
}

/** Título de la hoja de detalle: «Entrada · 9:02 a. m.». */
fun tituloDetalleMarcaje(m: Marcaje, de24: Boolean = true): String = "${m.tipo.texto} · ${formatoHora(m.horaLocal, de24)}"

/** Subtítulo: «Lunes, 14 de diciembre». */
fun subtituloDetalleMarcaje(m: Marcaje): String = runCatching { fechaLarga(m.fechaLocal).replaceFirstChar { it.uppercase() } }.getOrDefault(m.fechaLocal)
