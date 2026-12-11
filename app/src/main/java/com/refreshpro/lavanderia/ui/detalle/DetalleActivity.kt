package com.refreshpro.lavanderia.ui.detalle

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.refreshpro.lavanderia.R
import com.refreshpro.lavanderia.databinding.ActivityDetalleBinding
import com.refreshpro.lavanderia.di.factory
import com.refreshpro.lavanderia.domain.model.EstadoPedido
import com.refreshpro.lavanderia.domain.model.Pedido
import com.refreshpro.lavanderia.ui.BaseActivity
import com.refreshpro.lavanderia.ui.mapa.MapaActivity
import com.refreshpro.lavanderia.ui.pedidos.NuevoPedidoActivity
import com.refreshpro.lavanderia.utils.Extras
import com.refreshpro.lavanderia.utils.colorRes
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class DetalleActivity : BaseActivity() {

    private lateinit var binding: ActivityDetalleBinding
    private val vm: DetalleViewModel by viewModels { factory() }

    private var pedidoId: String = ""
    private var pedidoActual: Pedido? = null
    private var eliminando = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetalleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val id = intent.getStringExtra(Extras.PEDIDO_ID)
        if (id == null) {
            finish()
            return
        }
        pedidoId = id
        vm.cargar(id)

        binding.btnVerMapa.setOnClickListener {
            startActivity(Intent(this, MapaActivity::class.java).putExtra(Extras.PEDIDO_ID, pedidoId))
        }
        binding.btnAvanzar.setOnClickListener { vm.avanzarEstado(pedidoId) }
        binding.btnEditar.setOnClickListener {
            startActivity(Intent(this, NuevoPedidoActivity::class.java).putExtra(Extras.PEDIDO_ID, pedidoId))
        }
        binding.btnEliminar.setOnClickListener { confirmarEliminar() }
        binding.btnLlamar.setOnClickListener {
            val pedido = pedidoActual ?: return@setOnClickListener
            abrir(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + pedido.telefono)))
        }
        binding.btnComoLlegar.setOnClickListener {
            val pedido = pedidoActual ?: return@setOnClickListener
            val coordenadas = "${pedido.latitud},${pedido.longitud}"
            // Primero intenta la navegación de Google Maps; si no está, usa cualquier app de mapas
            val navegacion = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$coordenadas"))
                .setPackage("com.google.android.apps.maps")
            val alternativa = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$coordenadas?q=$coordenadas"))
            abrir(navegacion, alternativa)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.estado.collect { estado ->
                    binding.progreso.visibility = if (estado is DetalleEstado.Cargando) View.VISIBLE else View.GONE
                    when (estado) {
                        is DetalleEstado.Datos -> mostrar(estado.pedido)
                        DetalleEstado.NoEncontrado -> {
                            if (eliminando) {
                                Toast.makeText(this@DetalleActivity, "Pedido eliminado", Toast.LENGTH_SHORT).show()
                            }
                            finish()
                        }
                        DetalleEstado.Cargando -> Unit
                    }
                }
            }
        }
    }

    private fun confirmarEliminar() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Eliminar pedido")
            .setMessage("¿Seguro que quieres eliminar este pedido? Esta acción no se puede deshacer.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ ->
                eliminando = true
                vm.eliminar(pedidoId)
            }
            .show()
    }

    private fun abrir(intent: Intent, alternativa: Intent? = null) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            if (alternativa != null) {
                abrir(alternativa)
            } else {
                Toast.makeText(this, "No hay una app para esta acción", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun mostrar(pedido: Pedido) {
        pedidoActual = pedido
        with(binding) {
            tvCodigo.text = "Pedido #${pedido.id.take(8).uppercase(Locale.ROOT)}"
            tvEstado.text = pedido.estadoPedido.etiqueta
            tvEstado.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this@DetalleActivity, pedido.estadoPedido.colorRes())
            )
            tvCliente.text = pedido.clienteNombre
            tvTelefono.text = pedido.telefono
            tvServicio.text = pedido.servicio
            tvFecha.text = pedido.fechaRecojo
            tvPrendas.text = pedido.cantidadPrendas.toString()
            tvDireccion.text = pedido.puntoRecojo
            tvCoordenadas.text = String.format(Locale.US, "%.5f, %.5f", pedido.latitud, pedido.longitud)
            tvObservaciones.text = pedido.observaciones.ifBlank { "Sin observaciones" }
            tvSync.text = if (pedido.sincronizado) "☁ Sincronizado con la nube" else "⏳ Pendiente de sincronizar"

            // Foto de evidencia: primero la local (funciona offline), luego la de la nube
            val modelo: Any? = pedido.fotoLocal?.let { File(it) }?.takeIf { it.exists() } ?: pedido.fotoUrl
            if (modelo == null) {
                ivFoto.visibility = View.GONE
                tvFotoVacia.visibility = View.VISIBLE
            } else {
                Glide.with(this@DetalleActivity).load(modelo).into(ivFoto)
                ivFoto.visibility = View.VISIBLE
                tvFotoVacia.visibility = View.GONE
            }

            // Permisos por rol: el ADMIN cambia el estado y gestiona todo; el CLIENTE solo
            // puede editar o eliminar mientras el pedido siga pendiente.
            val siguiente = pedido.estadoPedido.siguiente()
            if (siguiente == null || !vm.esAdmin) {
                btnAvanzar.visibility = View.GONE
            } else {
                btnAvanzar.visibility = View.VISIBLE
                btnAvanzar.text = "Marcar como ${siguiente.etiqueta}"
            }
            val puedeGestionar = vm.esAdmin || pedido.estadoPedido == EstadoPedido.PENDIENTE
            btnEditar.visibility = if (puedeGestionar) View.VISIBLE else View.GONE
            btnEliminar.visibility = if (puedeGestionar) View.VISIBLE else View.GONE
        }
    }
}
