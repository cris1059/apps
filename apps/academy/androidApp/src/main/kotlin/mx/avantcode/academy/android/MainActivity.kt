package mx.avantcode.academy.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import mx.avantcode.academy.android.hola.HolaPantalla
import mx.avantcode.academy.android.tema.TemaAC
import org.koin.compose.viewmodel.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            TemaAC {
                HolaPantalla(nombreApp = "AvantCode Academy", viewModel = koinViewModel())
            }
        }
    }
}
