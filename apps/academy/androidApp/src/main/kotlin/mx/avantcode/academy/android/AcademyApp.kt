package mx.avantcode.academy.android

import android.app.Application
import mx.avantcode.academy.di.iniciarAcademyAndroid

class AcademyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        iniciarAcademyAndroid(ambiente = BuildConfig.AMBIENTE, version = BuildConfig.VERSION_NAME)
    }
}
