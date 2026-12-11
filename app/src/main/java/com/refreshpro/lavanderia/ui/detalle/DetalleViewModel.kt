package com.refreshpro.lavanderia.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.refreshpro.lavanderia.domain.model.Pedido
import com.refreshpro.lavanderia.domain.model.Rol
import com.refreshpro.lavanderia.domain.repository.AuthRepository
import com.refreshpro.lavanderia.domain.repository.PedidoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetalleEstado {
    data object Cargando : DetalleEstado
    data class Datos(val pedido: Pedido) : DetalleEstado
    data object NoEncontrado : DetalleEstado
}

class DetalleViewModel(
    private val pedidos: PedidoRepository,
    private val auth: AuthRepository
) : ViewModel() {

    val esAdmin: Boolean get() = auth.usuarioActual()?.rol == Rol.ADMIN

    private val _estado = MutableStateFlow<DetalleEstado>(DetalleEstado.Cargando)
    val estado: StateFlow<DetalleEstado> = _estado.asStateFlow()

    private var observando: Job? = null

    fun cargar(id: String) {
        if (observando != null) return
        observando = viewModelScope.launch {
            pedidos.observarPorId(id).collect { pedido ->
                _estado.value = if (pedido == null) DetalleEstado.NoEncontrado else DetalleEstado.Datos(pedido)
            }
        }
    }

    fun avanzarEstado(id: String) {
        viewModelScope.launch { pedidos.avanzarEstado(id) }
    }

    fun eliminar(id: String) {
        viewModelScope.launch { pedidos.eliminar(id) }
    }
}
