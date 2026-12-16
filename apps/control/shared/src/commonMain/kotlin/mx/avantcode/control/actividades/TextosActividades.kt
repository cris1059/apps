package mx.avantcode.control.actividades

import mx.avantcode.control.jornada.TextoConTono
import mx.avantcode.control.jornada.Tono
import mx.avantcode.control.jornada.fechaCorta

/* Textos de «Mis actividades» (C5): los mismos de la web (`Actividades.jsx`). */

const val TITULO_ACTIVIDADES = "Mis actividades"
const val VER_TODAS_ACTIVIDADES = "Ver todas"
const val SIN_ACTIVIDADES_PENDIENTES = "No tienes actividades pendientes"
const val SIN_ACTIVIDADES_AYUDA = "Cuando te asignen una, aparece aquí."
const val ACTIVIDAD_EN_REVISION = "En revisión: falta que la aprueben"
const val ACTIVIDAD_COMPLETADA = "Completada"
const val CERRAR_ACTIVIDADES = "Listo"

/** Texto del botón para avanzarla: «Empezar» o «Enviar a revisión». */
fun textoAvanzar(siguiente: EstadoActividad): String = when (siguiente) {
    EstadoActividad.EN_PROGRESO -> "Empezar"
    EstadoActividad.EN_REVISION -> "Enviar a revisión"
    else -> siguiente.texto
}

/** Insignia del estado, con los tonos de la web (pendiente ámbar, en progreso violeta, en revisión neutra, completada verde). */
fun insigniaEstado(estado: EstadoActividad): TextoConTono = when (estado) {
    EstadoActividad.PENDIENTE -> TextoConTono(estado.texto, Tono.AVISO)
    EstadoActividad.EN_PROGRESO -> TextoConTono(estado.texto, Tono.INFO)
    EstadoActividad.EN_REVISION -> TextoConTono(estado.texto, Tono.NEUTRO)
    EstadoActividad.COMPLETADA -> TextoConTono(estado.texto, Tono.OK)
}

/** Insignia de la prioridad: baja neutra, media violeta, alta ámbar, urgente roja. */
fun insigniaPrioridad(prioridad: String): TextoConTono = when (prioridad) {
    "baja" -> TextoConTono("Baja", Tono.NEUTRO)
    "alta" -> TextoConTono("Alta", Tono.AVISO)
    "urgente" -> TextoConTono("Urgente", Tono.ERROR)
    else -> TextoConTono("Media", Tono.INFO)
}

/** «Para el mar 16 dic» o «Venció el lun 14 dic» (en ámbar); `null` sin fecha límite. */
fun textoFechaLimite(a: Actividad): TextoConTono? = a.fechaLimite?.let {
    if (a.vencida) TextoConTono("Venció el ${fechaCorta(it)}", Tono.AVISO) else TextoConTono("Para el ${fechaCorta(it)}", Tono.NEUTRO)
}

/** «Te la asignó Administrador Demo». */
fun textoAsignada(a: Actividad): String = "Te la asignó ${a.creadaPor ?: "tu empresa"}"

/** Lo que ya no se puede avanzar desde la app: «En revisión: falta que la aprueben» o «Completada». */
fun textoSinAccion(a: Actividad): String? = when (a.estadoActividad) {
    EstadoActividad.EN_REVISION -> ACTIVIDAD_EN_REVISION
    EstadoActividad.COMPLETADA -> ACTIVIDAD_COMPLETADA
    else -> null
}

/** Etiqueta para el lector de pantalla de una actividad (una sola, en orden de lectura). */
fun etiquetaActividad(a: Actividad): String = buildList {
    add(a.titulo)
    add("Estado: ${a.estadoActividad.texto}")
    add("Prioridad ${insigniaPrioridad(a.prioridad).texto.lowercase()}")
    textoFechaLimite(a)?.let { add(it.texto) }
}.joinToString(". ")

/** Subtítulo de la tarjeta en Hoy: «2 pendientes · 1 en revisión». */
fun resumenActividades(lista: List<Actividad>): String? {
    val porHacer = lista.count { it.estadoActividad == EstadoActividad.PENDIENTE || it.estadoActividad == EstadoActividad.EN_PROGRESO }
    val revision = lista.count { it.estadoActividad == EstadoActividad.EN_REVISION }
    val partes = buildList {
        if (porHacer > 0) add("$porHacer por hacer")
        if (revision > 0) add("$revision en revisión")
    }
    return partes.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
