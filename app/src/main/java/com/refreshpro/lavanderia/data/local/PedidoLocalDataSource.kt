package com.refreshpro.lavanderia.data.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.refreshpro.lavanderia.domain.model.EstadoPedido
import com.refreshpro.lavanderia.domain.model.Pedido
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** Acceso a la tabla de pedidos en SQLite. Todas las operaciones corren en Dispatchers.IO. */
class PedidoLocalDataSource(private val db: AppDatabase) {

    // Contador que se incrementa con cada cambio: así los Flow se vuelven a consultar solos.
    private val cambios = MutableStateFlow(0)

    private fun notificar() {
        cambios.update { it + 1 }
    }

    suspend fun upsert(pedido: Pedido) {
        withContext(Dispatchers.IO) {
            db.writableDatabase.insertWithOnConflict(
                AppDatabase.TABLA_PEDIDOS, null, pedido.aValores(), SQLiteDatabase.CONFLICT_REPLACE
            )
        }
        notificar()
    }

    suspend fun obtener(id: String): Pedido? = withContext(Dispatchers.IO) {
        db.readableDatabase.query(
            AppDatabase.TABLA_PEDIDOS, null, "id = ?", arrayOf(id), null, null, null
        ).use { c -> if (c.moveToFirst()) c.aPedido() else null }
    }

    suspend fun listarVisibles(uid: String, esAdmin: Boolean): List<Pedido> =
        withContext(Dispatchers.IO) {
            if (esAdmin) {
                consultar("eliminado = 0", emptyArray(), "actualizadoEn DESC")
            } else {
                consultar("eliminado = 0 AND ownerUid = ?", arrayOf(uid), "actualizadoEn DESC")
            }
        }

    /** Cambios locales que aún no se subieron a la nube (incluye borrados lógicos). */
    suspend fun pendientes(uid: String, esAdmin: Boolean): List<Pedido> =
        withContext(Dispatchers.IO) {
            if (esAdmin) {
                consultar("sincronizado = 0", emptyArray(), "actualizadoEn ASC")
            } else {
                consultar("sincronizado = 0 AND ownerUid = ?", arrayOf(uid), "actualizadoEn ASC")
            }
        }

    suspend fun sincronizadosVisibles(uid: String, esAdmin: Boolean): List<Pedido> =
        withContext(Dispatchers.IO) {
            if (esAdmin) {
                consultar("sincronizado = 1 AND eliminado = 0", emptyArray(), null)
            } else {
                consultar("sincronizado = 1 AND eliminado = 0 AND ownerUid = ?", arrayOf(uid), null)
            }
        }

    fun observarVisibles(uid: String, esAdmin: Boolean): Flow<List<Pedido>> =
        cambios.map { listarVisibles(uid, esAdmin) }

    fun observar(id: String): Flow<Pedido?> =
        cambios.map { obtener(id)?.takeIf { !it.eliminado } }

    /**
     * Marca el pedido como sincronizado SOLO si no cambió mientras se subía
     * (compara actualizadoEn); si cambió, queda pendiente para la próxima vuelta.
     */
    suspend fun marcarSincronizado(id: String, enviadoEn: Long, fotoUrl: String?, sincronizado: Boolean) {
        withContext(Dispatchers.IO) {
            db.writableDatabase.execSQL(
                """
                UPDATE ${AppDatabase.TABLA_PEDIDOS} SET
                    fotoUrl = CASE WHEN actualizadoEn = ? THEN COALESCE(?, fotoUrl) ELSE fotoUrl END,
                    sincronizado = CASE WHEN actualizadoEn = ? THEN ? ELSE 0 END
                WHERE id = ?
                """.trimIndent(),
                arrayOf<Any?>(enviadoEn, fotoUrl, enviadoEn, if (sincronizado) 1 else 0, id)
            )
        }
        notificar()
    }

    suspend fun eliminarFisico(id: String) {
        withContext(Dispatchers.IO) {
            db.writableDatabase.delete(AppDatabase.TABLA_PEDIDOS, "id = ?", arrayOf(id))
        }
        notificar()
    }

    private fun consultar(seleccion: String, args: Array<String>, orden: String?): List<Pedido> =
        db.readableDatabase.query(
            AppDatabase.TABLA_PEDIDOS, null, seleccion, args, null, null, orden
        ).use { c ->
            val lista = mutableListOf<Pedido>()
            while (c.moveToNext()) lista.add(c.aPedido())
            lista
        }

    private fun Pedido.aValores(): ContentValues = ContentValues().apply {
        put("id", id)
        put("clienteNombre", clienteNombre)
        put("telefono", telefono)
        put("servicio", servicio)
        put("fechaRecojo", fechaRecojo)
        put("cantidadPrendas", cantidadPrendas)
        put("estadoPedido", estadoPedido.name)
        put("puntoRecojo", puntoRecojo)
        put("latitud", latitud)
        put("longitud", longitud)
        put("clienteCorreo", clienteCorreo)
        put("ownerUid", ownerUid)
        put("observaciones", observaciones)
        put("fotoLocal", fotoLocal)
        put("fotoUrl", fotoUrl)
        put("sincronizado", if (sincronizado) 1 else 0)
        put("eliminado", if (eliminado) 1 else 0)
        put("actualizadoEn", actualizadoEn)
    }

    private fun Cursor.texto(columna: String): String = getString(getColumnIndexOrThrow(columna))

    private fun Cursor.textoONulo(columna: String): String? {
        val i = getColumnIndexOrThrow(columna)
        return if (isNull(i)) null else getString(i)
    }

    private fun Cursor.aPedido(): Pedido = Pedido(
        id = texto("id"),
        clienteNombre = texto("clienteNombre"),
        telefono = texto("telefono"),
        servicio = texto("servicio"),
        fechaRecojo = texto("fechaRecojo"),
        cantidadPrendas = getInt(getColumnIndexOrThrow("cantidadPrendas")),
        estadoPedido = EstadoPedido.valueOf(texto("estadoPedido")),
        puntoRecojo = texto("puntoRecojo"),
        latitud = getDouble(getColumnIndexOrThrow("latitud")),
        longitud = getDouble(getColumnIndexOrThrow("longitud")),
        clienteCorreo = texto("clienteCorreo"),
        ownerUid = texto("ownerUid"),
        observaciones = texto("observaciones"),
        fotoLocal = textoONulo("fotoLocal"),
        fotoUrl = textoONulo("fotoUrl"),
        sincronizado = getInt(getColumnIndexOrThrow("sincronizado")) == 1,
        eliminado = getInt(getColumnIndexOrThrow("eliminado")) == 1,
        actualizadoEn = getLong(getColumnIndexOrThrow("actualizadoEn"))
    )
}
