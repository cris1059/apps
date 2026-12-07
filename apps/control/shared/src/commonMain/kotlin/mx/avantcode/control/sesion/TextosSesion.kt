package mx.avantcode.control.sesion

/*
  Textos de Entrar, Dos pasos y Contraseña: los mismos de la web (`Entrar.jsx`, `PrimerAcceso.jsx`),
  aquí una sola vez para Android e iOS.
*/

const val MARCA_CONTROL = "AvantCode Control"

// Marca visible (con el prefijo de `MarcaAC`) y panel oscuro de Entrar. MARCA_CONTROL es lo que lee el lector de pantalla.
const val MARCA_PRODUCTO = "CONTROL"
const val PANEL_ETIQUETA = "Asistencia de tu equipo"
const val PANEL_FRASE = "Tu jornada,"
const val PANEL_FRASE_TENUE = "en orden."

// Entrar
const val TITULO_ENTRAR = "Inicia sesión"
const val SUBTITULO_ENTRAR = "Con el correo y la contraseña que te dio tu empresa."
const val ETIQUETA_CORREO = "Correo"
const val ETIQUETA_CONTRASENA = "Contraseña"
const val BOTON_ENTRAR = "Entrar"
const val BOTON_OLVIDE = "¿Olvidaste tu contraseña?"
const val BOTON_USAR_KIOSCO = "Usar este equipo como kiosco"

// ¿Olvidaste tu contraseña? (hoja)
const val TITULO_OLVIDE = "Recupera tu acceso"
const val TEXTO_OLVIDE_EQUIPO =
    "Si eres parte de un equipo, pídele al dueño de tu empresa que te envíe una contraseña temporal nueva desde Personas."
const val TEXTO_OLVIDE_DUENO = "Si eres el dueño, escríbenos a contacto@avantcode.mx."
const val CORREO_CONTACTO = "contacto@avantcode.mx"
const val BOTON_ESCRIBIR_CONTACTO = "Escribir a contacto"
const val BOTON_VOLVER_ENTRAR = "Volver a iniciar sesión"

// Mostrar u ocultar la contraseña (etiqueta del botón del ojo)
const val MOSTRAR_CONTRASENA = "Mostrar contraseña"
const val OCULTAR_CONTRASENA = "Ocultar contraseña"

// Dos pasos
const val TITULO_DOS_PASOS = "Verificación en dos pasos"
const val SUBTITULO_DOS_PASOS = "Escribe el código de 6 dígitos de tu app autenticadora, o uno de tus códigos de respaldo."
const val ETIQUETA_CODIGO = "Código"
const val ETIQUETA_CODIGO_RESPALDO = "Código de respaldo"
const val AYUDA_CODIGO_RESPALDO = "8 letras y números, por ejemplo ABCD-EF23."
const val BOTON_USAR_RESPALDO = "Usar un código de respaldo"
const val BOTON_USAR_APP = "Usar el código de la app"
const val BOTON_VERIFICAR = "Verificar"
const val BOTON_VOLVER = "Volver"

// Contraseña (primer acceso o cambio)
fun tituloContrasena(primerAcceso: Boolean) = if (primerAcceso) "Crea tu contraseña" else "Cambiar contraseña"
fun subtituloContrasena(primerAcceso: Boolean) =
    if (primerAcceso) "Entraste con una contraseña temporal. Crea la tuya para continuar."
    else "Se cerrará tu sesión en los demás equipos."
const val ETIQUETA_CONTRASENA_ACTUAL = "Contraseña actual"
const val ETIQUETA_CONTRASENA_NUEVA = "Nueva contraseña"
const val ETIQUETA_CONTRASENA_CONFIRMAR = "Confirma la contraseña"
const val AYUDA_CONTRASENA_NUEVA = "Al menos 8 caracteres, con letras y números."
const val ERROR_NO_COINCIDE = "No coincide con la nueva contraseña."
const val BOTON_GUARDAR_CONTRASENA = "Guardar contraseña"
const val BOTON_SALIR = "Salir"
const val BOTON_CANCELAR = "Cancelar"
