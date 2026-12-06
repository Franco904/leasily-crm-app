package com.fstengineering.leasilycrm.signin.infra.stores

import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.projections.SyncState
import com.fstengineering.leasilycrm.signin.application.models.SignInResultReadModel
import com.fstengineering.leasilycrm.signin.application.stores.CorretorSessionStore

class CorretorSessionStoreImpl(
    private val encryptedLocalStorage: LocalStorage<EncryptedPreferences>,
) : CorretorSessionStore {
    override suspend fun storeSignedInCorretor(signInResult: SignInResultReadModel) {
        encryptedLocalStorage.savePreferences { prefs ->
            prefs.copy(
                remoteId = signInResult.remoteId,
                name = signInResult.name,
                creciNumber = signInResult.creci,
                profilePictureUrl = signInResult.profilePictureUrl,
                corretorContractVersion = signInResult.contractVersion,
                corretorSyncStateId = SyncState.Synced.id,
            )
        }
    }
}
