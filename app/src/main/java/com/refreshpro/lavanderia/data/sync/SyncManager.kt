package com.refreshpro.lavanderia.data.sync

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import com.refreshpro.lavanderia.data.local.PedidoLocalDataSource
import com.refreshpro.lavanderia.data.remote.firebase.FotoRemoteDataSource
import com.refreshpro.lavanderia.data.remote.firebase.PedidoRemoteDataSource
import com.refreshpro.lavanderia.domain.model.Pedido
import com.refreshpro.lavanderia.domain.model.Rol
import com.refreshpro.lavanderia.domain.repository.AuthRepository
import com.refreshpro.lavanderia.utils.mensajeDe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * Sincroniza SQLite <-> Firebase.
 *  1) SUBE los cambios locales pendientes (altas, ediciones, borrados y fotos).
 *  2) BAJA los cambios de la nube (gana el más reciente según actualizadoEn).
 * Sin duplicados: el id del pedido (UUID) es el id del documento y set() es idempotente.
 * Se ejecuta sola cuando vuelve la conexión y cada vez que se guarda un cambio.
 */
class SyncManager(
    private val local: PedidoLocalDataSource,
    private val remoto: PedidoRemoteDataSource,
    private val fotos: FotoRemoteDataSource,
    private val auth: AuthRepository,
    private val red: NetworkMonitor,
    private val alcance: CoroutineScope
) {
    private val _estado = MutableStateFlow<SyncEstado>(SyncEstado.Inactivo)
    val estado: StateFlow<SyncEstado> = _estado.asStateFlow()

    private val mutex = Mutex()

    /** Escucha la conexión: cada vez que hay internet, sincroniza automáticamente. */
    fun iniciar() {
        alcance.launch {
            red.enLinea.collect { conectado -> if (conectado) sincronizar() }
        }
    }

    fun solicitarSincronizacion() {
        if (red.enLinea.value) alcance.launch { sincronizar() }
    }

    suspend fun sincronizar() {
        mutex.withLock {
            val usuario = auth.usuarioActual() ?: return@withLock
            if (!red.enLinea.value) return@withLock

            _estado.value = SyncEstado.Sincronizando
            val esAdmin = usuario.rol == Rol.ADMIN
            var errores = 0
            var ultimoError = ""
            try {
                // 1) Subir pendientes (cada elemento es independiente: uno que falle no frena al resto)
                for (pedido in local.pendientes(usuario.uid, esAdmin)) {
                    try {
                        subir(pedido)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        errores++
                        ultimoError = mensajeDe(e)
                        Log.w(TAG, "No se pudo subir ${pedido.id}", e)
                    }
                }
                // 2) Bajar lo que hay en la nube.
                // Si el servidor aún no está disponible, no es un error para el usuario:
                // lo local ya está guardado y se volverá a bajar en la próxima sincronización.
                try {
                    val remotos = remoto.obtenerVisibles(usuario.uid, esAdmin)
                    aplicarRemotos(remotos, usuario.uid, esAdmin)
                } catch (e: FirebaseFirestoreException) {
                    if (e.code != FirebaseFirestoreException.Code.UNAVAILABLE) throw e
                    Log.w(TAG, "Descarga pospuesta: servidor no disponible", e)
                }

                _estado.value = if (errores == 0) {
                    SyncEstado.Exito(System.currentTimeMillis())
                } else {
                    SyncEstado.Error("$errores cambio(s) sin sincronizar: $ultimoError")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Fallo la sincronización", e)
                _estado.value = SyncEstado.Error(mensajeDe(e))
            }
        }
    }

    private suspend fun subir(pedido: Pedido) {
        if (pedido.eliminado) {
            remoto.eliminar(pedido.id)
            fotos.eliminar(pedido.ownerUid, pedido.id)
            local.eliminarFisico(pedido.id)
            return
        }

        var fotoUrl: String? = pedido.fotoUrl
        var falloFoto: Exception? = null
        val archivo = pedido.fotoLocal?.let { File(it) }
        if (fotoUrl == null && archivo != null && archivo.exists()) {
            try {
                fotoUrl = fotos.subir(pedido.ownerUid, pedido.id, archivo)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                falloFoto = e
            }
        }

        // Los datos se suben aunque la foto falle; el pedido queda pendiente para reintentar la foto
        remoto.guardar(pedido.copy(fotoUrl = fotoUrl))
        local.marcarSincronizado(pedido.id, pedido.actualizadoEn, fotoUrl, sincronizado = falloFoto == null)
        if (falloFoto != null) throw falloFoto
    }

    private suspend fun aplicarRemotos(remotos: List<Pedido>, uid: String, esAdmin: Boolean) {
        val idsRemotos = remotos.map { it.id }.toSet()

        for (r in remotos) {
            val l = local.obtener(r.id)
            when {
                // Nuevo en la nube (por ejemplo, creado desde otro dispositivo)
                l == null -> local.upsert(r)
                // Cambió en la nube y aquí no hay cambios pendientes: gana el más reciente
                l.sincronizado && r.actualizadoEn > l.actualizadoEn -> local.upsert(
                    r.copy(fotoLocal = if (r.fotoUrl == l.fotoUrl) l.fotoLocal else null)
                )
                // Con cambios locales pendientes: no se pisan (ya se subieron arriba)
                else -> Unit
            }
        }

        // Pedidos ya sincronizados que ya no existen en la nube (borrados desde otro dispositivo)
        for (l in local.sincronizadosVisibles(uid, esAdmin)) {
            if (l.id !in idsRemotos) local.eliminarFisico(l.id)
        }
    }

    companion object {
        private const val TAG = "SyncManager"
    }
}
