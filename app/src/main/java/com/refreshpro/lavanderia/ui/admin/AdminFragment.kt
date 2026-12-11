package com.refreshpro.lavanderia.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.refreshpro.lavanderia.R
import com.refreshpro.lavanderia.data.sync.SyncEstado
import com.refreshpro.lavanderia.databinding.FragmentAdminBinding
import com.refreshpro.lavanderia.di.factory
import com.refreshpro.lavanderia.domain.model.EstadoPedido
import com.refreshpro.lavanderia.ui.home.HomeActivity
import com.refreshpro.lavanderia.ui.home.MainViewModel
import com.refreshpro.lavanderia.utils.ponerTitulo
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Panel solo para el rol ADMIN: estadísticas generales y control de la sincronización. */
class AdminFragment : Fragment() {

    private var _binding: FragmentAdminBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels { factory() }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnGestionar.setOnClickListener {
            (activity as? HomeActivity)?.irA(R.id.nav_pedidos)
        }
        binding.btnSincronizar.setOnClickListener { vm.sincronizarAhora() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.listaPedidos.collect { lista -> // para el ADMIN son todos los pedidos
                        binding.tvTotalPedidos.text = lista.size.toString()
                        binding.tvTotalPrendas.text = lista.sumOf { it.cantidadPrendas }.toString()
                        binding.tvTotalClientes.text = lista.map { it.ownerUid }.distinct().size.toString()
                        binding.tvAdminPendientes.text =
                            lista.count { it.estadoPedido == EstadoPedido.PENDIENTE }.toString()
                        binding.tvAdminConfirmados.text =
                            lista.count { it.estadoPedido == EstadoPedido.CONFIRMADO }.toString()
                        binding.tvAdminFinalizados.text =
                            lista.count { it.estadoPedido == EstadoPedido.FINALIZADO }.toString()
                    }
                }
                launch {
                    vm.estadoSync.collect { estado ->
                        binding.tvUltimaSync.text = when (estado) {
                            is SyncEstado.Exito ->
                                "Última sincronización: " +
                                    DateFormat.getTimeInstance().format(Date(estado.momento))
                            is SyncEstado.Sincronizando -> "Sincronizando…"
                            is SyncEstado.Error -> "Error: ${estado.mensaje}"
                            SyncEstado.Inactivo -> "Sin sincronizar en esta sesión"
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ponerTitulo("Panel de administración")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
