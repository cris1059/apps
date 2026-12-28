package mx.avantcode.control.sesion

/*
  Textos de Perfil › Seguridad (verificación en dos pasos) y Perfil › Permisos, iguales en Android e iOS.
  Los de dos pasos siguen a la web (`ActivarDosPasos.jsx` y `MiCuenta.jsx`).
*/

// ---------- Verificación en dos pasos ----------
const val FILA_DOS_PASOS = "Verificación en dos pasos"
const val DOS_PASOS_ACTIVADA = "Activada"
const val DOS_PASOS_DESACTIVADA = "Desactivada"
fun estadoDosPasos(activa: Boolean) = if (activa) DOS_PASOS_ACTIVADA else DOS_PASOS_DESACTIVADA

const val TITULO_ACTIVAR_DOS_PASOS = "Activar la verificación en dos pasos"
const val TEXTO_ACTIVAR_DOS_PASOS =
    "Además de tu contraseña, al entrar se pedirá un código de 6 dígitos de una app autenticadora en tu celular."
const val DOS_PASOS_PASO_1 = "1. Abre tu app autenticadora (Google Authenticator, Microsoft Authenticator u otra)."
const val DOS_PASOS_PASO_2 = "2. Escanea este código o agrega la clave a mano."
const val DOS_PASOS_PASO_3 = "3. Escribe el código de 6 dígitos que te muestra."
const val DOS_PASOS_ETIQUETA_QR = "Código QR para la app autenticadora"
const val DOS_PASOS_CLAVE = "¿No puedes escanearlo? Escribe esta clave en la app:"
const val BOTON_COPIAR_CLAVE = "Copiar clave"
const val ETIQUETA_CODIGO_6 = "Código de 6 dígitos"
const val BOTON_ACTIVAR = "Activar"
const val BOTON_AHORA_NO = "Ahora no"
const val DOS_PASOS_REVISANDO = "Revisando…"

const val TITULO_DOS_PASOS_ACTIVADA = "Verificación en dos pasos activada"
const val TEXTO_CODIGOS_RESPALDO =
    "Guarda estos códigos de respaldo en un lugar seguro. Si pierdes tu celular, cada uno te deja entrar una sola vez. " +
        "No los volverás a ver."
const val BOTON_COPIAR_CODIGOS = "Copiar códigos"
const val BOTON_COMPARTIR_CODIGOS = "Compartir códigos"
const val BOTON_YA_LOS_GUARDE = "Ya los guardé"
const val TEXTO_COPIADO = "Copiado."

const val TITULO_DESACTIVAR_DOS_PASOS = "Desactivar la verificación en dos pasos"
const val TEXTO_DESACTIVAR_DOS_PASOS = "Confirma con tu contraseña y un código de tu app."
const val TEXTO_DESACTIVAR_DOS_PASOS_SIN_CONTRASENA = "Confirma con un código de tu app."
const val BOTON_DESACTIVAR = "Desactivar"
const val TEXTO_DOS_PASOS_DESACTIVADA = "Listo: la verificación en dos pasos quedó desactivada."

/** Los códigos de respaldo en texto, uno por línea (para copiar o compartir). */
fun textoCodigosRespaldo(codigos: List<String>) = codigos.joinToString("\n")

// ---------- Permisos del equipo ----------
const val PERFIL_SECCION_PERMISOS = "Permisos"
const val PERMISO_UBICACION = "Ubicación"
const val PERMISO_CAMARA = "Cámara"
const val BOTON_ABRIR_AJUSTES_PERMISO = "Abrir ajustes"
const val AYUDA_PERMISOS = "La ubicación se usa solo al marcar; la cámara, solo para leer el QR del kiosco."

/** Android no pide la cámara: el lector de QR de Google Play Services usa la suya. */
const val AYUDA_PERMISOS_SOLO_UBICACION = "La ubicación se usa solo al marcar."

/** Estado de un permiso del equipo, leído por cada plataforma. */
enum class EstadoPermiso { PERMITIDO, APROXIMADO, NEGADO, SIN_PREGUNTAR }

fun textoPermiso(estado: EstadoPermiso): String = when (estado) {
    EstadoPermiso.PERMITIDO -> "Permitida"
    EstadoPermiso.APROXIMADO -> "Solo aproximada"
    EstadoPermiso.NEGADO -> "Negada"
    EstadoPermiso.SIN_PREGUNTAR -> "Aún no se pide"
}

/** La cámara no tiene modo aproximado: si llegara así, cuenta como permitida. */
fun textoPermisoCamara(estado: EstadoPermiso): String = textoPermiso(if (estado == EstadoPermiso.APROXIMADO) EstadoPermiso.PERMITIDO else estado)

/** Nota bajo cada permiso cuando hace falta ir a Ajustes. `null` = no hace falta. */
fun ayudaPermisoUbicacion(estado: EstadoPermiso): String? = when (estado) {
    EstadoPermiso.NEGADO -> "Sin ubicación no puedes marcar desde la app. Permítela en Ajustes."
    EstadoPermiso.APROXIMADO -> "Con ubicación aproximada tu registro no se compara con la zona de tu sucursal. Activa la ubicación precisa en Ajustes."
    else -> null
}

fun ayudaPermisoCamara(estado: EstadoPermiso): String? = when (estado) {
    EstadoPermiso.NEGADO -> "Sin cámara no puedes leer el QR del kiosco. Permítela en Ajustes."
    else -> null
}

/** Se muestra «Abrir ajustes» solo si hay algo que corregir allá. */
fun pideAjustes(estado: EstadoPermiso) = estado == EstadoPermiso.NEGADO || estado == EstadoPermiso.APROXIMADO

// ---------- Banner de Hoy sin permiso de ubicación (E6) ----------

const val BANNER_UBICACION_TITULO = "La ubicación está desactivada"
const val BANNER_UBICACION_TEXTO = "Sin ubicación no puedes marcar desde la app. Permítela en Ajustes."

/** El banner fijo de Hoy (E6) sale solo cuando la ubicación se negó: bloquea marcar. Sin preguntar aún, se pide al marcar. */
fun muestraBannerUbicacion(estado: EstadoPermiso): Boolean = estado == EstadoPermiso.NEGADO
