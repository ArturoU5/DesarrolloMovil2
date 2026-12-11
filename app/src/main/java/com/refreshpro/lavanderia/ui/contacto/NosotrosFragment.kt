package com.refreshpro.lavanderia.ui.contacto

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.refreshpro.lavanderia.R
import com.refreshpro.lavanderia.databinding.FragmentNosotrosBinding
import com.refreshpro.lavanderia.domain.model.Integrante
import com.refreshpro.lavanderia.utils.ponerTitulo

/** Quiénes somos, horario y el equipo de desarrollo (RecyclerView). */
class NosotrosFragment : Fragment(R.layout.fragment_nosotros) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentNosotrosBinding.bind(view)

        val adapter = IntegranteAdapter()
        binding.rvIntegrantes.layoutManager = LinearLayoutManager(requireContext())
        binding.rvIntegrantes.adapter = adapter
        adapter.submitList(EQUIPO)
    }

    override fun onResume() {
        super.onResume()
        ponerTitulo("Nosotros")
    }

    companion object {
        // Integrantes del grupo
        private val EQUIPO = listOf(
            Integrante("Guillermo Arturo Ugaz Montesinos", "Desarrollador Android (Kotlin)"),
            Integrante("Omar Alexander Córdova Pintado", "Desarrollador Android (Kotlin)"),
            Integrante("Angello Andre Ramírez Del Aguila", "Desarrollador Android (Kotlin)")
        )
    }
}
