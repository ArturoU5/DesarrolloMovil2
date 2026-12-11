package com.refreshpro.lavanderia.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Base de datos SQLite local: permite trabajar sin conexión y recuperar datos al reiniciar. */
class AppDatabase(context: Context) : SQLiteOpenHelper(context, NOMBRE, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLA_PEDIDOS (
                id TEXT PRIMARY KEY NOT NULL,
                clienteNombre TEXT NOT NULL,
                telefono TEXT NOT NULL,
                servicio TEXT NOT NULL,
                fechaRecojo TEXT NOT NULL,
                cantidadPrendas INTEGER NOT NULL,
                estadoPedido TEXT NOT NULL,
                puntoRecojo TEXT NOT NULL,
                latitud REAL NOT NULL,
                longitud REAL NOT NULL,
                clienteCorreo TEXT NOT NULL,
                ownerUid TEXT NOT NULL,
                observaciones TEXT NOT NULL DEFAULT '',
                fotoLocal TEXT,
                fotoUrl TEXT,
                sincronizado INTEGER NOT NULL DEFAULT 0,
                eliminado INTEGER NOT NULL DEFAULT 0,
                actualizadoEn INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLA_SERVICIOS (
                id INTEGER PRIMARY KEY NOT NULL,
                nombre TEXT NOT NULL,
                descripcion TEXT NOT NULL,
                precio REAL NOT NULL,
                unidad TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLA_PEDIDOS")
        db.execSQL("DROP TABLE IF EXISTS $TABLA_SERVICIOS")
        onCreate(db)
    }

    companion object {
        const val NOMBRE = "refreshpro.db"
        const val VERSION = 1
        const val TABLA_PEDIDOS = "pedidos"
        const val TABLA_SERVICIOS = "servicios"
    }
}
