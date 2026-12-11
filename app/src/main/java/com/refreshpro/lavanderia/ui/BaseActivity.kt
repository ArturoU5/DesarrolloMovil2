package com.refreshpro.lavanderia.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.refreshpro.lavanderia.RefreshProApp
import com.refreshpro.lavanderia.di.AppContainer
import com.refreshpro.lavanderia.ui.login.LoginActivity

/**
 * Activity base:
 *  - registra el ciclo de vida en Logcat (filtrar por "CicloVida")
 *  - restringe el acceso: si no hay sesión de Firebase, vuelve al Login.
 */
abstract class BaseActivity : AppCompatActivity() {

    private val nombre: String get() = this::class.java.simpleName

    protected val appContainer: AppContainer
        get() = (application as RefreshProApp).container

    /** Las pantallas públicas (Splash, Login, Registro) sobrescriben esto con false. */
    protected open val requiereSesion: Boolean
        get() = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("CicloVida", "$nombre -> onCreate")
    }

    override fun onStart() {
        super.onStart()
        Log.d("CicloVida", "$nombre -> onStart")
        if (requiereSesion && appContainer.authRepository.usuarioActual() == null) {
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
        }
    }

    override fun onResume() { super.onResume(); Log.d("CicloVida", "$nombre -> onResume") }
    override fun onPause() { super.onPause(); Log.d("CicloVida", "$nombre -> onPause") }
    override fun onStop() { super.onStop(); Log.d("CicloVida", "$nombre -> onStop") }
    override fun onDestroy() { super.onDestroy(); Log.d("CicloVida", "$nombre -> onDestroy") }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
