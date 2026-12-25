package com.fstengineering.leasilycrm.core.infra.localStorage

import com.fstengineering.leasilycrm.BuildConfig
import com.fstengineering.leasilycrm.core.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor.SignInCorretorResponseDto
import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.mappers.toCorretorReadModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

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

    /**
     * Emite o perfil guardado no aparelho a cada mudança; o campo não informado vem nulo, e sem
     * login a foto é sempre nula.
     */
    fun watchProfile(): Flow<AppResult<CorretorReadModel>> = flow {
        encryptedLocalStorage.readPreferences()
            .onError { emit(AppResult.Error(error = it)) }
            .onSuccess { prefsFlow ->
                emitAll(
                    prefsFlow
                        .map { prefs -> AppResult.Success(data = prefs.toCorretorReadModel()) }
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
            )
        }
    }

    /** Guarda nome e Creci só no aparelho, substituindo os anteriores; nulo apaga o campo. */
    suspend fun saveProfile(name: String?, creciNumber: String?): AppResult<Unit> {
        return encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(name = name, creciNumber = creciNumber)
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
