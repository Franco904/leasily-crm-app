package com.fstengineering.leasilycrm.core.infra.localStorage

import com.fstengineering.leasilycrm.BuildConfig
import com.fstengineering.leasilycrm.core.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor.SignInCorretorResponseDto
import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.mappers.toCorretorReadModel
import com.fstengineering.leasilycrm.core.infra.projections.SyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

class CorretorLocalStorage(
    private val encryptedLocalStorage: LocalStorage<EncryptedPreferences>,
) {
    suspend fun getIsSessionAlive(): Boolean {
        return encryptedLocalStorage.readPreferences()
            .fold(
                onError = { false },
                onSuccess = { prefsFlow -> prefsFlow.firstOrNull()?.sessionCookie != null },
            )
    }

    suspend fun getUpdatePending(): AppResult<UpdateCorretorDto?> {
        return encryptedLocalStorage.readPreferences()
            .fold(
                onError = { AppResult.Error(error = it) },
                onSuccess = { prefsFlow ->
                    val prefs = prefsFlow.firstOrNull()
                    val isPending = prefs?.corretorSyncStateId == SyncState.PendingSync.id

                    AppResult.Success(
                        data = if (isPending) UpdateCorretorDto(prefs?.creciNumber) else null,
                    )
                },
            )
    }

    fun watchProfile(): Flow<AppResult<CorretorReadModel>> = flow {
        encryptedLocalStorage.readPreferences()
            .onError { emit(AppResult.Error(error = it)) }
            .onSuccess { prefsFlow ->
                emitAll(
                    prefsFlow
                        .mapNotNull { prefs ->
                            AppResult.Success(
                                data = prefs.toCorretorReadModel() ?: return@mapNotNull null
                            )
                        }
                        .distinctUntilChanged()
                )
            }
    }

    fun watchProfilePictureUrl(): Flow<AppResult<String?>> = flow {
        encryptedLocalStorage.readPreferences()
            .onError { emit(AppResult.Error(error = it)) }
            .onSuccess { prefsFlow ->
                emitAll(
                    prefsFlow
                        .map { AppResult.Success<String?>(data = it.profilePictureUrl) }
                        .distinctUntilChanged()
                )
            }
    }

    suspend fun saveSignedIn(response: SignInCorretorResponseDto): AppResult<Unit> {
        return encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(
                remoteId = response.id,
                name = response.name,
                creciNumber = response.creciNumber,
                profilePictureUrl = response.profilePictureUrl,
                corretorContractVersion = BuildConfig.CONTRACT_VERSION,
                corretorSyncStateId = SyncState.Synced.id,
            )
        }
    }

    suspend fun saveCreci(creciNumber: String?): AppResult<Unit> {
        return encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(creciNumber = creciNumber)
        }
    }

    suspend fun saveUpdatePending(): AppResult<Unit> {
        return encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(corretorSyncStateId = SyncState.PendingSync.id)
        }
    }

    suspend fun saveUpdateSynced(): AppResult<Unit> {
        return encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(corretorSyncStateId = SyncState.Synced.id)
        }
    }

    suspend fun clearSession(): AppResult<Unit> {
        return encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(
                sessionCookie = null,
                name = null,
                creciNumber = null,
                profilePictureUrl = null,
            )
        }
    }
}
