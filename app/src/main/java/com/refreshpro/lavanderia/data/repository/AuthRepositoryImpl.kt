package com.refreshpro.lavanderia.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.refreshpro.lavanderia.domain.model.Rol
import com.refreshpro.lavanderia.domain.model.Usuario
import com.refreshpro.lavanderia.domain.repository.AuthRepository
import com.refreshpro.lavanderia.utils.Constantes
import com.refreshpro.lavanderia.utils.mensajeDe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** Autenticación con Firebase Authentication (correo y contraseña). */
class AuthRepositoryImpl : AuthRepository {

    // Se obtiene al usarlo: si falta google-services.json el error se muestra en pantalla
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun usuarioActual(): Usuario? = try {
        auth.currentUser?.aUsuario()
    } catch (e: IllegalStateException) {
        null
    }

    override suspend fun iniciarSesion(correo: String, clave: String): Result<Usuario> = try {
        val resultado = auth.signInWithEmailAndPassword(correo, clave).await()
        val usuario = resultado.user?.aUsuario()
            ?: throw IllegalStateException("No se pudo obtener el usuario")
        guardarPerfil(usuario)
        Result.success(usuario)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(mensajeDe(e), e))
    }

    override suspend fun registrar(nombre: String, correo: String, clave: String): Result<Usuario> = try {
        val resultado = auth.createUserWithEmailAndPassword(correo, clave).await()
        val usuario = resultado.user ?: throw IllegalStateException("No se pudo crear el usuario")
        usuario.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(nombre).build()).await()
        val perfil = usuario.aUsuario(nombre)
        guardarPerfil(perfil)
        Result.success(perfil)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(mensajeDe(e), e))
    }

    /**
     * Guarda el perfil en Firestore: usuarios/{uid} con nombre, correo y rol.
     * Es de mejor esfuerzo: si falla (sin red o sin permisos) no bloquea el ingreso.
     */
    private suspend fun guardarPerfil(usuario: Usuario) {
        try {
            withTimeoutOrNull(8_000L) {
                FirebaseFirestore.getInstance()
                    .collection(Constantes.COLECCION_USUARIOS)
                    .document(usuario.uid)
                    .set(
                        mapOf(
                            "nombre" to usuario.nombre,
                            "correo" to usuario.correo,
                            "rol" to usuario.rol.name
                        ),
                        SetOptions.merge()
                    )
                    .await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // No se interrumpe el inicio de sesión
        }
    }

    override fun cerrarSesion() {
        try {
            auth.signOut()
        } catch (e: IllegalStateException) {
            // Firebase no configurado: no hay sesión que cerrar
        }
    }

    private fun FirebaseUser.aUsuario(nombreForzado: String? = null): Usuario {
        val mail = email.orEmpty()
        val nombre = nombreForzado
            ?: displayName?.takeIf { it.isNotBlank() }
            ?: mail.substringBefore("@")
        val rol = if (mail.equals(Constantes.ADMIN_EMAIL, ignoreCase = true)) Rol.ADMIN else Rol.CLIENTE
        return Usuario(uid, nombre, mail, rol)
    }
}
