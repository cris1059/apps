package mx.avantcode.academy.hola

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mx.avantcode.core.common.Ambiente
import mx.avantcode.core.common.AppError
import mx.avantcode.core.common.Resultado
import mx.avantcode.core.network.SaludApi

/** Pantalla «hola» del SP-01: comprueba que la app llega al API. Se reemplaza por el login en SP-02. */
sealed interface HolaUiState {
    val ambiente: String

    data class Cargando(override val ambiente: String) : HolaUiState
    data class Conectado(override val ambiente: String, val servicio: String, val fechaServidor: String) : HolaUiState
    data class Error(override val ambiente: String, val mensaje: String) : HolaUiState
}

class HolaViewModel(
    private val saludApi: SaludApi,
    private val ambiente: Ambiente,
) : ViewModel() {
    private val _estado = MutableStateFlow<HolaUiState>(HolaUiState.Cargando(ambiente.name))
    val estado: StateFlow<HolaUiState> = _estado.asStateFlow()

    init {
        consultar()
    }

    fun consultar() {
        _estado.value = HolaUiState.Cargando(ambiente.name)
        viewModelScope.launch {
            _estado.value = when (val r = saludApi.consultar()) {
                is Resultado.Exito -> HolaUiState.Conectado(ambiente.name, r.valor.servicio, r.valor.fecha)
                is Resultado.Fallo -> HolaUiState.Error(ambiente.name, mensaje(r.error))
            }
        }
    }

    private fun mensaje(error: AppError): String = when (error) {
        AppError.SinConexion -> "Sin conexión con el servidor"
        is AppError.NoAutorizado -> error.mensaje ?: "Sesión no autorizada"
        is AppError.Servidor -> error.mensaje ?: "El servidor respondió ${error.estado}"
        is AppError.Desconocido -> "Error inesperado: ${error.detalle}"
    }
}
