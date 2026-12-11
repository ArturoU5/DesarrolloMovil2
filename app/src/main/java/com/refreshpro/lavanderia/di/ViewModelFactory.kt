package com.refreshpro.lavanderia.di

import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.refreshpro.lavanderia.RefreshProApp
import com.refreshpro.lavanderia.ui.detalle.DetalleViewModel
import com.refreshpro.lavanderia.ui.home.MainViewModel
import com.refreshpro.lavanderia.ui.login.AuthViewModel
import com.refreshpro.lavanderia.ui.mapa.MapaViewModel
import com.refreshpro.lavanderia.ui.pedidos.PedidoFormViewModel
import com.refreshpro.lavanderia.ui.servicios.ServiciosViewModel

/** Crea cada ViewModel entregándole sus dependencias (repositorios). */
class ViewModelFactory(private val c: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(c.authRepository)
            modelClass.isAssignableFrom(MainViewModel::class.java) ->
                MainViewModel(c.pedidoRepository, c.syncManager, c.networkMonitor, c.authRepository.usuarioActual())
            modelClass.isAssignableFrom(PedidoFormViewModel::class.java) ->
                PedidoFormViewModel(c.pedidoRepository, c.servicioRepository, c.authRepository)
            modelClass.isAssignableFrom(DetalleViewModel::class.java) ->
                DetalleViewModel(c.pedidoRepository, c.authRepository)
            modelClass.isAssignableFrom(ServiciosViewModel::class.java) ->
                ServiciosViewModel(c.servicioRepository)
            modelClass.isAssignableFrom(MapaViewModel::class.java) ->
                MapaViewModel(c.pedidoRepository)
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
        return viewModel as T
    }
}

fun ComponentActivity.factory(): ViewModelFactory =
    ViewModelFactory((application as RefreshProApp).container)

fun Fragment.factory(): ViewModelFactory =
    ViewModelFactory((requireActivity().application as RefreshProApp).container)
