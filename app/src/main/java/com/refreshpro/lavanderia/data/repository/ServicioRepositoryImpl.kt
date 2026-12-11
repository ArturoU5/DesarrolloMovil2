package com.refreshpro.lavanderia.data.repository

import android.util.Log
import com.refreshpro.lavanderia.data.local.ServicioLocalDataSource
import com.refreshpro.lavanderia.data.remote.api.ApiService
import com.refreshpro.lavanderia.domain.model.Servicio
import com.refreshpro.lavanderia.domain.repository.ResultadoServicios
import com.refreshpro.lavanderia.domain.repository.ServicioRepository
import com.refreshpro.lavanderia.utils.mensajeDe
import kotlinx.coroutines.CancellationException
import java.io.IOException

/** Consume el servicio REST y guarda el resultado en SQLite para verlo sin conexión. */
class ServicioRepositoryImpl(
    private val api: ApiService,
    private val local: ServicioLocalDataSource
) : ServicioRepository {

    override suspend fun obtenerServicios(): ResultadoServicios = try {
        val remotos = api.obtenerServicios().mapNotNull { it.aDominio() }
        if (remotos.isEmpty()) throw IOException("El servicio no devolvió datos")
        local.reemplazarTodos(remotos)
        ResultadoServicios(remotos, desdeCache = false, error = null)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Sin internet o servidor caído: se muestran los datos guardados
        val guardados = local.listar()
        if (guardados.isNotEmpty()) {
            ResultadoServicios(guardados, desdeCache = true, error = mensajeDe(e))
        } else {
            // Nunca se pudo descargar: se usa el catálogo incluido en la app (la lista nunca sale vacía)
            Log.w("ServicioRepository", "No se pudo descargar el catálogo; se usa el incluido", e)
            ResultadoServicios(CATALOGO_INCLUIDO, desdeCache = false, error = null)
        }
    }

    override suspend fun nombresDisponibles(): List<String> =
        local.listar().map { it.nombre }.ifEmpty { CATALOGO_INCLUIDO.map { it.nombre } }

    companion object {
        /** Mismo contenido que api/servicios.json: respaldo si el servicio REST no responde. */
        val CATALOGO_INCLUIDO = listOf(
            Servicio(1, "Lavado por kilo", "Lavado y secado de ropa de uso diario, doblada y embolsada.", 6.0, "por kilo"),
            Servicio(2, "Lavado en seco", "Cuidado especial para trajes, abrigos y prendas delicadas.", 25.0, "por prenda"),
            Servicio(3, "Planchado", "Planchado profesional, listo para colgar o guardar.", 3.5, "por prenda"),
            Servicio(4, "Edredones y cobertores", "Lavado profundo de piezas grandes con secado completo.", 35.0, "por pieza"),
            Servicio(5, "Lavado de zapatillas", "Limpieza, desinfección y secado de zapatillas.", 20.0, "por par")
        )

        /** Se usan solo si nunca se pudo descargar el catálogo (primer uso sin conexión). */
        val SERVICIOS_POR_DEFECTO = listOf(
            "Lavado por kilo",
            "Lavado en seco",
            "Planchado",
            "Edredones y cobertores",
            "Lavado de zapatillas"
        )
    }
}
