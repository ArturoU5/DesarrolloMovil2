package com.refreshpro.lavanderia.domain.repository

import com.refreshpro.lavanderia.domain.model.Pedido
import kotlinx.coroutines.flow.Flow

interface PedidoRepository {
    /** Pedidos que el usuario actual puede ver (ADMIN: todos; CLIENTE: los suyos). */
    fun observarVisibles(): Flow<List<Pedido>>
    fun observarPorId(id: String): Flow<Pedido?>
    suspend fun obtenerPorId(id: String): Pedido?
    suspend fun guardar(pedido: Pedido)
    suspend fun avanzarEstado(id: String)
    suspend fun eliminar(id: String)
}
