package com.refreshpro.lavanderia.domain.repository

import com.refreshpro.lavanderia.domain.model.Servicio

data class ResultadoServicios(
    val servicios: List<Servicio>,
    val desdeCache: Boolean,
    val error: String?
)

interface ServicioRepository {
    suspend fun obtenerServicios(): ResultadoServicios
    suspend fun nombresDisponibles(): List<String>
}
