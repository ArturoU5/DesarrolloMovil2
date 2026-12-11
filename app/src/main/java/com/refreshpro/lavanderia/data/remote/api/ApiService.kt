package com.refreshpro.lavanderia.data.remote.api

import retrofit2.http.GET

interface ApiService {
    /** GET {API_BASE_URL}servicios.json -> catálogo de servicios de la lavandería. */
    @GET("servicios.json")
    suspend fun obtenerServicios(): List<ServicioDto>
}
