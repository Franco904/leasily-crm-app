package com.fstengineering.leasilycrm.core.application.services

import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class CorretorSessionService(
    private val corretorLocalStorage: CorretorLocalStorage,
    private val corretorApi: CorretorApi,
) {
    private val _corretorSessionEvents = MutableSharedFlow<CorretorSessionEvent>()
    val corretorSessionEvents: Flow<CorretorSessionEvent> = _corretorSessionEvents.asSharedFlow()

    /**
     * Encerra a sessão no back-end como best-effort (falha ignorada: a sessão local é encerrada
     * de qualquer forma) e, em seguida, no dispositivo.
     */
    suspend fun onCorretorInitiatedSignOut() {
        corretorApi.signOut()
        endSession(event = CorretorSessionEvent.CorretorInitiatedSignOutEvent)
    }

    /**
     * Encerra a sessão só no dispositivo: o back-end já a considera inválida, e acioná-lo de novo
     * resultaria em outro 401/403.
     */
    suspend fun onSessionExpired() {
        endSession(event = CorretorSessionEvent.SessionExpiredEvent)
    }

    private suspend fun endSession(event: CorretorSessionEvent) {
        corretorLocalStorage.clearSession()
        _corretorSessionEvents.emit(event)
    }

    sealed interface CorretorSessionEvent {
        data object CorretorInitiatedSignOutEvent : CorretorSessionEvent
        data object SessionExpiredEvent : CorretorSessionEvent
    }
}
