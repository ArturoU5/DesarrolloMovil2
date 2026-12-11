package com.refreshpro.lavanderia.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.refreshpro.lavanderia.R
import com.refreshpro.lavanderia.data.sync.SyncEstado
import com.refreshpro.lavanderia.databinding.ActivityHomeBinding
import com.refreshpro.lavanderia.di.factory
import com.refreshpro.lavanderia.ui.BaseActivity
import com.refreshpro.lavanderia.ui.admin.AdminFragment
import com.refreshpro.lavanderia.ui.contacto.ContactosFragment
import com.refreshpro.lavanderia.ui.contacto.NosotrosFragment
import com.refreshpro.lavanderia.ui.login.LoginActivity
import com.refreshpro.lavanderia.ui.mapa.MapaActivity
import com.refreshpro.lavanderia.ui.pedidos.PedidosFragment
import com.refreshpro.lavanderia.ui.servicios.ServiciosFragment
import com.refreshpro.lavanderia.utils.Extras
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Pantalla principal: Navigation Drawer que muestra Fragments. */
class HomeActivity : BaseActivity() {

    private lateinit var binding: ActivityHomeBinding
    private val vm: MainViewModel by viewModels { factory() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        val toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbar, R.string.nav_open, R.string.nav_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Datos del usuario en la cabecera del menú
        val cabecera = binding.navView.getHeaderView(0)
        cabecera.findViewById<TextView>(R.id.tvNavNombre).text = vm.usuario?.nombre ?: ""
        cabecera.findViewById<TextView>(R.id.tvNavCorreo).text = vm.usuario?.correo ?: ""
        cabecera.findViewById<TextView>(R.id.tvNavRol).text = vm.usuario?.rol?.etiqueta ?: ""

        // Control basado en roles: la opción de administración solo la ve el ADMIN
        binding.navView.menu.findItem(R.id.nav_admin).isVisible = vm.esAdmin

        binding.navView.setNavigationItemSelectedListener { item ->
            abrirDestino(item.itemId)
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        binding.tvConexion.setOnClickListener { vm.sincronizarAhora() }

        // El botón atrás cierra el menú si está abierto
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        // Barra superior: estado online/offline y de sincronización
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(vm.enLinea, vm.estadoSync) { enLinea, estado -> enLinea to estado }
                    .collect { (enLinea, estado) -> actualizarBarra(enLinea, estado) }
            }
        }

        if (savedInstanceState == null) irA(R.id.nav_inicio)
    }

    private fun actualizarBarra(enLinea: Boolean, estado: SyncEstado) {
        when {
            !enLinea -> mostrarBarra(
                "Sin conexión: tus cambios se guardan en el dispositivo y se sincronizarán después",
                R.color.estado_pendiente
            )
            estado is SyncEstado.Sincronizando -> mostrarBarra("Sincronizando…", R.color.primary)
            estado is SyncEstado.Error -> mostrarBarra(
                "Error de sincronización: ${estado.mensaje}. Toca para reintentar",
                R.color.estado_error
            )
            else -> binding.tvConexion.visibility = View.GONE
        }
    }

    private fun mostrarBarra(texto: String, colorRes: Int) {
        binding.tvConexion.text = texto
        binding.tvConexion.setBackgroundColor(ContextCompat.getColor(this, colorRes))
        binding.tvConexion.visibility = View.VISIBLE
    }

    /** Lo usan los Fragments para navegar a otra opción del menú. */
    fun irA(itemId: Int) {
        binding.navView.setCheckedItem(itemId)
        abrirDestino(itemId)
    }

    private fun abrirDestino(itemId: Int) {
        when (itemId) {
            R.id.nav_inicio -> mostrar(HomeFragment())
            R.id.nav_admin -> if (vm.esAdmin) mostrar(AdminFragment())
            R.id.nav_pedidos -> mostrar(PedidosFragment())
            R.id.nav_historial -> mostrar(
                PedidosFragment().apply { arguments = bundleOf(Extras.ARG_HISTORIAL to true) }
            )
            R.id.nav_servicios -> mostrar(ServiciosFragment())
            R.id.nav_contactos -> mostrar(ContactosFragment())
            R.id.nav_nosotros -> mostrar(NosotrosFragment())
            R.id.nav_mapa -> startActivity(Intent(this, MapaActivity::class.java))
            R.id.nav_logout -> cerrarSesion()
        }
    }

    private fun mostrar(fragmento: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.contenedor, fragmento)
            .commit()
    }

    private fun cerrarSesion() {
        appContainer.authRepository.cerrarSesion()
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
