package com.refreshpro.lavanderia.di

import android.content.Context
import com.refreshpro.lavanderia.data.local.AppDatabase
import com.refreshpro.lavanderia.data.local.PedidoLocalDataSource
import com.refreshpro.lavanderia.data.local.ServicioLocalDataSource
import com.refreshpro.lavanderia.data.remote.api.RetrofitClient
import com.refreshpro.lavanderia.data.remote.firebase.FotoRemoteDataSource
import com.refreshpro.lavanderia.data.remote.firebase.PedidoRemoteDataSource
import com.refreshpro.lavanderia.data.repository.AuthRepositoryImpl
import com.refreshpro.lavanderia.data.repository.PedidoRepositoryImpl
import com.refreshpro.lavanderia.data.repository.ServicioRepositoryImpl
import com.refreshpro.lavanderia.data.sync.NetworkMonitor
import com.refreshpro.lavanderia.data.sync.SyncManager
import com.refreshpro.lavanderia.domain.repository.AuthRepository
import com.refreshpro.lavanderia.domain.repository.PedidoRepository
import com.refreshpro.lavanderia.domain.repository.ServicioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Contenedor de dependencias (inyección manual): crea cada objeto una sola vez. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val networkMonitor = NetworkMonitor(appContext)

    private val database = AppDatabase(appContext)
    private val pedidoLocal = PedidoLocalDataSource(database)
    private val servicioLocal = ServicioLocalDataSource(database)
    private val pedidoRemoto = PedidoRemoteDataSource()
    private val fotoRemota = FotoRemoteDataSource()

    val authRepository: AuthRepository = AuthRepositoryImpl()

    val syncManager = SyncManager(
        pedidoLocal, pedidoRemoto, fotoRemota, authRepository, networkMonitor, alcanceApp
    )

    val pedidoRepository: PedidoRepository = PedidoRepositoryImpl(pedidoLocal, authRepository, syncManager)
    val servicioRepository: ServicioRepository = ServicioRepositoryImpl(RetrofitClient.api, servicioLocal)
}
