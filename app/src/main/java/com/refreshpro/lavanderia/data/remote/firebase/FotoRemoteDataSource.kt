package com.refreshpro.lavanderia.data.remote.firebase

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.refreshpro.lavanderia.utils.Constantes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException

/** Fotos de evidencia en Firebase Storage: evidencias/{uidDelDueño}/{idPedido}.jpg */
class FotoRemoteDataSource {

    private val storage by lazy { FirebaseStorage.getInstance() }

    private fun referencia(ownerUid: String, pedidoId: String) =
        storage.reference.child("${Constantes.CARPETA_EVIDENCIAS}/$ownerUid/$pedidoId.jpg")

    /** Sube la foto y devuelve su URL de descarga. */
    suspend fun subir(ownerUid: String, pedidoId: String, archivo: File): String =
        withTimeoutOrNull(Constantes.TIMEOUT_FOTO_MS) {
            val ref = referencia(ownerUid, pedidoId)
            ref.putFile(Uri.fromFile(archivo)).await()
            ref.downloadUrl.await().toString()
        } ?: throw IOException("Tiempo de espera agotado al subir la foto")

    /** Borra la foto (si no existe o falla, se ignora). */
    suspend fun eliminar(ownerUid: String, pedidoId: String) {
        try {
            referencia(ownerUid, pedidoId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Mejor esfuerzo: no debe impedir borrar el pedido
        }
    }
}
