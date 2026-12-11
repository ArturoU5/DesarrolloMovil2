package com.refreshpro.lavanderia.data.repository

import com.refreshpro.lavanderia.data.local.PedidoLocalDataSource
import com.refreshpro.lavanderia.data.sync.SyncManager
import com.refreshpro.lavanderia.domain.model.Pedido
import com.refreshpro.lavanderia.domain.model.Rol
import com.refreshpro.lavanderia.domain.repository.AuthRepository
import com.refreshpro.lavanderia.domain.repository.PedidoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Offline-first: toda operación escribe primero en SQLite (así funciona sin internet)
 * y luego pide una sincronización con Firebase.
 */
class PedidoRepositoryImpl(
    private val local: PedidoLocalDataSource,
    private val auth: AuthRepository,
    private val sync: SyncManager
) : PedidoRepository {

    override fun observarVisibles(): Flow<List<Pedido>> {
        val usuario = auth.usuarioActual() ?: return flowOf(emptyList())
        return local.observarVisibles(usuario.uid, usuario.rol == Rol.ADMIN)
    }

    override fun observarPorId(id: String): Flow<Pedido?> = local.observar(id)

    override suspend fun obtenerPorId(id: String): Pedido? = local.obtener(id)?.takeIf { !it.eliminado }

    override suspend fun guardar(pedido: Pedido) {
        val usuario = auth.usuarioActual() ?: throw IllegalStateException("Debes iniciar sesión")
        val existente = local.obtener(pedido.id)
        val esAdmin = usuario.rol == Rol.ADMIN
        val aGuardar = pedido.copy(
            ownerUid = existente?.ownerUid ?: pedido.ownerUid.ifBlank { usuario.uid },
            // Solo el administrador puede cambiar el estado de un pedido existente
            estadoPedido = if (existente != null && !esAdmin) existente.estadoPedido else pedido.estadoPedido,
            sincronizado = false,
            eliminado = false,
            actualizadoEn = System.currentTimeMillis()
        )
        local.upsert(aGuardar)
        sync.solicitarSincronizacion()
    }

    override suspend fun avanzarEstado(id: String) {
        val usuario = auth.usuarioActual() ?: return
        if (usuario.rol != Rol.ADMIN) return
        val pedido = local.obtener(id) ?: return
        val siguiente = pedido.estadoPedido.siguiente() ?: return
        local.upsert(
            pedido.copy(
                estadoPedido = siguiente,
                sincronizado = false,
                actualizadoEn = System.currentTimeMillis()
            )
        )
        sync.solicitarSincronizacion()
    }

    override suspend fun eliminar(id: String) {
        val pedido = local.obtener(id) ?: return
        // Borrado lógico: se elimina en la nube en la próxima sincronización
        local.upsert(
            pedido.copy(
                eliminado = true,
                sincronizado = false,
                actualizadoEn = System.currentTimeMillis()
            )
        )
        sync.solicitarSincronizacion()
    }
}
