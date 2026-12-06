package mx.avantcode.control.android

import android.app.Application
import mx.avantcode.control.di.iniciarControlAndroid

class ControlApp : Application() {
    override fun onCreate() {
        super.onCreate()
        iniciarControlAndroid(ambiente = BuildConfig.AMBIENTE, version = BuildConfig.VERSION_NAME)
    }
}
