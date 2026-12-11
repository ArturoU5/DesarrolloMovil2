package com.refreshpro.lavanderia.ui.home

import android.content.Intent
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
import com.refreshpro.lavanderia.databinding.FragmentHomeBinding
import com.refreshpro.lavanderia.di.factory
import com.refreshpro.lavanderia.domain.model.EstadoPedido
import com.refreshpro.lavanderia.ui.mapa.MapaActivity
import com.refreshpro.lavanderia.ui.pedidos.NuevoPedidoActivity
import com.refreshpro.lavanderia.utils.Fotos
import com.refreshpro.lavanderia.utils.ponerTitulo
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels { factory() }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.tvSaludo.text = "Hola, ${vm.usuario?.nombre ?: "usuario"}"
        binding.tvResumen.text =
            if (vm.esAdmin) "Resumen de todos los pedidos" else "Resumen de tus pedidos"
        binding.imgBanner.setImageResource(Fotos.inicio(requireContext()))

        binding.btnVerPedidos.setOnClickListener { (activity as? HomeActivity)?.irA(R.id.nav_pedidos) }
        binding.btnServicios.setOnClickListener { (activity as? HomeActivity)?.irA(R.id.nav_servicios) }
        binding.btnNuevoPedido.setOnClickListener {
            startActivity(Intent(requireContext(), NuevoPedidoActivity::class.java))
        }
        binding.btnVerMapa.setOnClickListener {
            startActivity(Intent(requireContext(), MapaActivity::class.java))
        }

        // El resumen se actualiza solo cuando cambian los datos
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.listaPedidos.collect { lista ->
                    binding.tvPendientes.text =
                        lista.count { it.estadoPedido == EstadoPedido.PENDIENTE }.toString()
                    binding.tvConfirmados.text =
                        lista.count { it.estadoPedido == EstadoPedido.CONFIRMADO }.toString()
                    binding.tvFinalizados.text =
                        lista.count { it.estadoPedido == EstadoPedido.FINALIZADO }.toString()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ponerTitulo("Inicio")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
