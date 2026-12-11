package com.refreshpro.lavanderia.domain.repository

import com.refreshpro.lavanderia.domain.model.Usuario

interface AuthRepository {
    fun usuarioActual(): Usuario?
    suspend fun iniciarSesion(correo: String, clave: String): Result<Usuario>
    suspend fun registrar(nombre: String, correo: String, clave: String): Result<Usuario>
    fun cerrarSesion()
}
