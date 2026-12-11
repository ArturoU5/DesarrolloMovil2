package com.refreshpro.lavanderia.domain.model

data class Usuario(
    val uid: String,
    val nombre: String,
    val correo: String,
    val rol: Rol
)
