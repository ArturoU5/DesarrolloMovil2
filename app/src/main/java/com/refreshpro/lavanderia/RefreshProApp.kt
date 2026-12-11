package com.refreshpro.lavanderia

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.refreshpro.lavanderia.di.AppContainer

class RefreshProApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Solo en modo depuración: Firestore escribe en Logcat (tag "Firestore") qué está pasando.
        // Sirve para ver errores de conexión o permisos. En el APK release queda apagado.
        if (BuildConfig.DEBUG) {
            try {
                FirebaseFirestore.setLoggingEnabled(true)
            } catch (e: Exception) {
                // Firebase sin configurar: no se interrumpe el inicio de la app
            }
        }
        container = AppContainer(this)
        // Sincroniza automáticamente cada vez que vuelve la conexión
        container.syncManager.iniciar()
    }
}
