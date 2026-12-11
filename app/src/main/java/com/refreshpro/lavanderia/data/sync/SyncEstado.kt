package com.refreshpro.lavanderia.data.sync

sealed interface SyncEstado {
    data object Inactivo : SyncEstado
    data object Sincronizando : SyncEstado
    data class Exito(val momento: Long) : SyncEstado
    data class Error(val mensaje: String) : SyncEstado
}
