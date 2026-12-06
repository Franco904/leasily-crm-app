package com.fstengineering.leasilycrm.core.application.stores

interface CorretorSessionSharedStore {
    suspend fun isSessionAlive(): Boolean

    suspend fun clearSessionState()
}
