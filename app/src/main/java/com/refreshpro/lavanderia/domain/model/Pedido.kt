package com.refreshpro.lavanderia.domain.model

/**
 * Pedido de lavandería. El id es un UUID: se genera en el dispositivo y se usa también como
 * id del documento en Firestore, así la sincronización nunca crea duplicados.
 */
data class Pedido(
    val id: String,
    val clienteNombre: String,
    val telefono: String,
    val servicio: String,
    val fechaRecojo: String,
    val cantidadPrendas: Int,
    val estadoPedido: EstadoPedido,
    val puntoRecojo: String,
    val latitud: Double,
    val longitud: Double,
    val clienteCorreo: String = "",
    val ownerUid: String = "",
    val observaciones: String = "",
    /** Ruta de la foto de evidencia guardada en el dispositivo. */
    val fotoLocal: String? = null,
    /** URL de la foto en Firebase Storage. */
    val fotoUrl: String? = null,
    /** false = tiene cambios pendientes de subir a la nube. */
    val sincronizado: Boolean = false,
    /** Borrado lógico: se elimina de la nube en la próxima sincronización. */
    val eliminado: Boolean = false,
    val actualizadoEn: Long = 0L
)
