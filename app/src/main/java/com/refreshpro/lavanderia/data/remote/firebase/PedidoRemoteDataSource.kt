package com.refreshpro.lavanderia.data.remote.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.refreshpro.lavanderia.domain.model.EstadoPedido
import com.refreshpro.lavanderia.domain.model.Pedido
import com.refreshpro.lavanderia.utils.Constantes
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/** Sincronización de pedidos con Cloud Firestore. El id del documento es el UUID del pedido. */
class PedidoRemoteDataSource {

    // Se obtiene al usarlo: así la app no se cae si todavía falta google-services.json
    private val coleccion by lazy { FirebaseFirestore.getInstance().collection(Constantes.COLECCION_PEDIDOS) }

    private suspend fun <T : Any> conTiempo(bloque: suspend () -> T): T =
        withTimeoutOrNull(Constantes.TIMEOUT_REMOTO_MS) { bloque() }
            ?: throw IOException(
                "Firestore no respondió en ${Constantes.TIMEOUT_REMOTO_MS / 1000} s " +
                    "(revisa la conexión del dispositivo)"
            )

    /**
     * set() es idempotente: repetir el envío actualiza el mismo documento (sin duplicados).
     * Importante: set().await() y delete().await() devuelven null cuando salen BIEN (Task<Void>).
     * Por eso se devuelve Unit: si no, withTimeoutOrNull confundía "éxito" con "tiempo agotado".
     */
    suspend fun guardar(pedido: Pedido) {
        conTiempo {
            coleccion.document(pedido.id).set(pedido.aMapa()).await()
            Unit
        }
    }

    suspend fun eliminar(id: String) {
        conTiempo {
            coleccion.document(id).delete().await()
            Unit
        }
    }

    /**
     * Descarga los pedidos desde el servidor. Si Firestore todavía se está conectando responde
     * UNAVAILABLE; en ese caso se reintenta hasta 3 veces esperando un poco entre intentos.
     */
    suspend fun obtenerVisibles(uid: String, esAdmin: Boolean): List<Pedido> {
        val consulta: Query = if (esAdmin) coleccion else coleccion.whereEqualTo("ownerUid", uid)
        var intento = 1
        while (true) {
            try {
                return conTiempo {
                    consulta.get(Source.SERVER).await().documents.mapNotNull { it.aPedido() }
                }
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.UNAVAILABLE || intento >= 3) throw e
                delay(2_000L * intento)
                intento++
            }
        }
    }

    private fun Pedido.aMapa(): Map<String, Any?> = hashMapOf(
        "clienteNombre" to clienteNombre,
        "telefono" to telefono,
        "servicio" to servicio,
        "fechaRecojo" to fechaRecojo,
        "cantidadPrendas" to cantidadPrendas,
        "estadoPedido" to estadoPedido.name,
        "puntoRecojo" to puntoRecojo,
        "latitud" to latitud,
        "longitud" to longitud,
        "clienteCorreo" to clienteCorreo,
        "ownerUid" to ownerUid,
        "observaciones" to observaciones,
        "fotoUrl" to fotoUrl,
        "actualizadoEn" to actualizadoEn
    )

    private fun DocumentSnapshot.aPedido(): Pedido? {
        val estado = getString("estadoPedido")
            ?.let { nombre -> EstadoPedido.values().firstOrNull { it.name == nombre } }
            ?: return null
        return Pedido(
            id = id,
            clienteNombre = getString("clienteNombre").orEmpty(),
            telefono = getString("telefono").orEmpty(),
            servicio = getString("servicio").orEmpty(),
            fechaRecojo = getString("fechaRecojo").orEmpty(),
            cantidadPrendas = (getLong("cantidadPrendas") ?: 0L).toInt(),
            estadoPedido = estado,
            puntoRecojo = getString("puntoRecojo").orEmpty(),
            latitud = getDouble("latitud") ?: 0.0,
            longitud = getDouble("longitud") ?: 0.0,
            clienteCorreo = getString("clienteCorreo").orEmpty(),
            ownerUid = getString("ownerUid").orEmpty(),
            observaciones = getString("observaciones").orEmpty(),
            fotoLocal = null,
            fotoUrl = getString("fotoUrl"),
            sincronizado = true,
            eliminado = false,
            actualizadoEn = getLong("actualizadoEn") ?: 0L
        )
    }
}
