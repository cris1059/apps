package mx.avantcode.control.red

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Red por defecto del sistema (requiere `ACCESS_NETWORK_STATE`). Vive lo que la app. */
class MonitorRedAndroid(contexto: Context) : MonitorRed {
    private val gestor = contexto.getSystemService(ConnectivityManager::class.java)
    private val _conectado = MutableStateFlow(hayInternet())
    override val conectado: StateFlow<Boolean> = _conectado.asStateFlow()

    init {
        gestor?.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _conectado.value = true
                }

                override fun onLost(network: Network) {
                    _conectado.value = false
                }

                override fun onCapabilitiesChanged(network: Network, capacidades: NetworkCapabilities) {
                    _conectado.value = capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            },
        )
    }

    private fun hayInternet(): Boolean {
        val red = gestor?.activeNetwork ?: return false
        return gestor.getNetworkCapabilities(red)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
