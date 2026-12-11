package com.refreshpro.lavanderia.data.local

import android.content.ContentValues
import com.refreshpro.lavanderia.domain.model.Servicio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Caché local del catálogo de servicios obtenido por REST (permite verlo sin conexión). */
class ServicioLocalDataSource(private val db: AppDatabase) {

    suspend fun reemplazarTodos(servicios: List<Servicio>) {
        withContext(Dispatchers.IO) {
            val base = db.writableDatabase
            base.beginTransaction()
            try {
                base.delete(AppDatabase.TABLA_SERVICIOS, null, null)
                servicios.forEach { s ->
                    val valores = ContentValues().apply {
                        put("id", s.id)
                        put("nombre", s.nombre)
                        put("descripcion", s.descripcion)
                        put("precio", s.precio)
                        put("unidad", s.unidad)
                    }
                    base.insert(AppDatabase.TABLA_SERVICIOS, null, valores)
                }
                base.setTransactionSuccessful()
            } finally {
                base.endTransaction()
            }
        }
    }

    suspend fun listar(): List<Servicio> = withContext(Dispatchers.IO) {
        db.readableDatabase.query(
            AppDatabase.TABLA_SERVICIOS, null, null, null, null, null, "id ASC"
        ).use { c ->
            val lista = mutableListOf<Servicio>()
            while (c.moveToNext()) {
                lista.add(
                    Servicio(
                        id = c.getInt(c.getColumnIndexOrThrow("id")),
                        nombre = c.getString(c.getColumnIndexOrThrow("nombre")),
                        descripcion = c.getString(c.getColumnIndexOrThrow("descripcion")),
                        precio = c.getDouble(c.getColumnIndexOrThrow("precio")),
                        unidad = c.getString(c.getColumnIndexOrThrow("unidad"))
                    )
                )
            }
            lista
        }
    }
}
