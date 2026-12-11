package com.refreshpro.lavanderia.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.refreshpro.lavanderia.data.sync.NetworkMonitor
import com.refreshpro.lavanderia.data.sync.SyncEstado
import com.refreshpro.lavanderia.data.sync.SyncManager
import com.refreshpro.lavanderia.domain.model.Pedido
import com.refreshpro.lavanderia.domain.model.Rol
import com.refreshpro.lavanderia.domain.model.Usuario
import com.refreshpro.lavanderia.domain.repository.PedidoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Estado compartido por las pantallas del menú lateral (pedidos, conexión y sincronización). */
class MainViewModel(
    pedidos: PedidoRepository,
    private val sync: SyncManager,
    red: NetworkMonitor,
    val usuario: Usuario?
) : ViewModel() {

    val esAdmin: Boolean = usuario?.rol == Rol.ADMIN

    val listaPedidos: StateFlow<List<Pedido>> =
        pedidos.observarVisibles().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val enLinea: StateFlow<Boolean> = red.enLinea
    val estadoSync: StateFlow<SyncEstado> = sync.estado

    init {
        sync.solicitarSincronizacion()
    }

    fun sincronizarAhora() {
        sync.solicitarSincronizacion()
    }
}
