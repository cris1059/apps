package mx.avantcode.control.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.avantcode.control.sesion.SesionControl
import mx.avantcode.control.sesion.mensajeDe

data class DosPasosUi(
    val codigo: String = "",
    val enviando: Boolean = false,
    val error: String? = null,
) {
    private val limpio get() = codigo.filter { it.isLetterOrDigit() }

    /** 6 dígitos de la app autenticadora u 8 caracteres de un código de respaldo. */
    val puedeEnviar: Boolean get() = !enviando && (limpio.length == 6 && limpio.all { it.isDigit() } || limpio.length == 8)
}

class DosPasosViewModel(private val sesion: SesionControl) : ViewModel() {
    private val _ui = MutableStateFlow(DosPasosUi())
    val ui: StateFlow<DosPasosUi> = _ui.asStateFlow()

    fun cambiarCodigo(v: String) {
        _ui.update { it.copy(codigo = v.take(12), error = null) }
        // Con 6 dígitos se envía solo, como en la web.
        if (v.length == 6 && v.all { it.isDigit() }) verificar()
    }

    fun verificar() {
        val actual = _ui.value
        if (!actual.puedeEnviar) return
        _ui.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            val error = sesion.verificarCodigo(actual.codigo)
            _ui.update { if (error == null) DosPasosUi() else it.copy(enviando = false, codigo = "", error = mensajeDe(error)) }
        }
    }

    fun cancelar() = sesion.cancelarDesafio()
}
