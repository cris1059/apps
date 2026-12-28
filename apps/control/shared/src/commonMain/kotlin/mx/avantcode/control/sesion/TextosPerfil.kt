package mx.avantcode.control.sesion

/*
  Textos de Perfil, PIN del kiosco y Bloqueo: los de la web (`MiCuenta.jsx`, `sesion.js`),
  aquí una sola vez para Android e iOS. Desde Swift: `TextosPerfilKt.CONSTANTE`.
*/

// Perfil
const val TITULO_PERFIL = "Perfil"

/** Encabezados de las secciones de Perfil (B4). */
const val PERFIL_SECCION_CUENTA = "Cuenta"
const val PERFIL_SECCION_SEGURIDAD = "Seguridad"
const val PERFIL_SECCION_LEGAL = "Legal"
const val ETIQUETA_NOMBRE = "Nombre"
const val ETIQUETA_ROL = "Rol"
const val ETIQUETA_PUESTO = "Puesto"
const val ETIQUETA_NUMERO_EMPLEADO = "Número de empleado"
const val ETIQUETA_EMPRESA = "Empresa"
const val FILA_CAMBIAR_CONTRASENA = "Cambiar contraseña"
const val FILA_PIN_KIOSCO = "PIN del kiosco"
const val BOTON_CERRAR_SESION = "Cerrar sesión"

/** Los nombres de rol de la web (`ROLES` en `sesion.js`). Un rol desconocido se muestra tal cual. */
fun nombreRol(rol: String): String = when (rol) {
    "dueno" -> "Dueño"
    "administrador" -> "Administrador"
    "rh" -> "Recursos Humanos"
    "supervisor" -> "Supervisor"
    "empleado" -> "Empleado"
    else -> rol
}

// Desbloqueo con biometría
const val ETIQUETA_BIOMETRIA = "Desbloquear con huella, rostro o código"
const val AYUDA_BIOMETRIA = "Se pide al volver a abrir la app."
const val TEXTO_SIN_BIOMETRIA = "Este equipo no tiene huella, rostro ni código configurados."
const val TITULO_ACTIVAR_BIOMETRIA = "Activar el desbloqueo"
const val TITULO_DESBLOQUEAR = "Desbloquear AvantCode Control"

// PIN del kiosco
const val TITULO_PIN = "PIN del kiosco"
const val TEXTO_PIN =
    "Con tu número de empleado y este PIN marcas en la tableta de tu sucursal. Son 4 a 6 números, ni repetidos ni seguidos."
const val ETIQUETA_PIN_NUEVO = "PIN nuevo"
const val ETIQUETA_PIN_CONFIRMAR = "Confirma el PIN"
const val ETIQUETA_PIN_CONTRASENA = "Tu contraseña"
const val BOTON_GUARDAR_PIN = "Guardar PIN"
const val BOTON_CERRAR = "Cerrar"
const val TITULO_PIN_SIN_CONTRASENA = "Primero crea una contraseña"
const val TEXTO_PIN_SIN_CONTRASENA =
    "Para guardar un PIN se pide tu contraseña de Control. Entras desde Mi AvantCode, así que crea una primero."
const val BOTON_CREAR_CONTRASENA = "Crear contraseña"

fun textoPinListo(numeroEmpleado: String): String =
    if (numeroEmpleado.isEmpty()) "Listo. Tu PIN nuevo ya funciona en el kiosco."
    else "Listo. En el kiosco escribe tu número de empleado ($numeroEmpleado) y tu PIN nuevo."

// Contraseña guardada desde Perfil (mismo mensaje que la web); se muestra en Perfil al volver
const val TEXTO_CONTRASENA_CAMBIADA = "Listo: tu contraseña cambió. Se cerraron tus sesiones en otros dispositivos."
const val TEXTO_CONTRASENA_CREADA = "Listo: ya puedes entrar también con tu correo y esta contraseña."

// Bloqueo
fun saludoBloqueo(nombre: String) = "Hola, ${nombre.substringBefore(' ')}"
const val TEXTO_BLOQUEO = "Desbloquea para continuar."
const val BOTON_DESBLOQUEAR = "Desbloquear"
