package com.refreshpro.lavanderia.ui.contacto

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.refreshpro.lavanderia.R
import com.refreshpro.lavanderia.databinding.FragmentContactosBinding
import com.refreshpro.lavanderia.di.factory
import com.refreshpro.lavanderia.ui.home.MainViewModel
import com.refreshpro.lavanderia.utils.ponerTitulo

/** Datos de contacto, mapa del local y formulario de consulta (se envía por correo). */
class ContactosFragment : Fragment() {

    private var _binding: FragmentContactosBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels { factory() }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContactosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Mapa con la ubicación del local
        (childFragmentManager.findFragmentById(R.id.mapaLocal) as? SupportMapFragment)?.getMapAsync { mapa ->
            val local = LatLng(LOCAL_LAT, LOCAL_LNG)
            mapa.addMarker(
                MarkerOptions().position(local).title("RefreshPro Clean").snippet("Av. Tumbes Norte 100, Tumbes")
            )
            mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(local, 15f))
        }

        binding.btnLlamar.setOnClickListener {
            abrir(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+51987654321")))
        }
        binding.btnWhatsapp.setOnClickListener {
            abrir(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/51987654321")))
        }

        binding.etMensaje.doAfterTextChanged { binding.tilMensaje.error = null }
        binding.btnLimpiar.setOnClickListener {
            binding.etMensaje.setText("")
            binding.tilMensaje.error = null
        }
        binding.btnEnviar.setOnClickListener { enviarConsulta() }
    }

    private fun enviarConsulta() {
        val mensaje = binding.etMensaje.text.toString().trim()
        if (mensaje.length < 10) {
            binding.tilMensaje.error = "Escribe tu consulta (mínimo 10 caracteres)"
            return
        }
        val remitente = vm.usuario?.let { "${it.nombre} (${it.correo})" } ?: ""
        abrir(
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:contacto@refreshpro.com"))
                .putExtra(Intent.EXTRA_SUBJECT, "Consulta RefreshPro Clean")
                .putExtra(Intent.EXTRA_TEXT, "$mensaje\n\n— $remitente")
        )
    }

    private fun abrir(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(requireContext(), "No hay una app para esta acción", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        ponerTitulo("Contáctanos")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        // Ubicación del local (Tumbes). Cambiar por las coordenadas reales del negocio.
        private const val LOCAL_LAT = -3.5712
        private const val LOCAL_LNG = -80.4551
    }
}
