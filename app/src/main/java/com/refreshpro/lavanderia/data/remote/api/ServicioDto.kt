package com.refreshpro.lavanderia.data.remote.api

import com.refreshpro.lavanderia.domain.model.Servicio

/** Objeto tal como llega del servicio REST (todo nullable: Gson no valida nulos de Kotlin). */
data class ServicioDto(
    val id: Int? = null,
    val nombre: String? = null,
    val descripcion: String? = null,
    val precio: Double? = null,
    val unidad: String? = null
) {
    fun aDominio(): Servicio? {
        if (id == null || nombre.isNullOrBlank()) return null
        return Servicio(id, nombre, descripcion.orEmpty(), precio ?: 0.0, unidad.orEmpty())
    }
}
