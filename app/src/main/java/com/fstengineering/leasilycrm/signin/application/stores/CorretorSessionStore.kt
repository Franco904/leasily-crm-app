package com.fstengineering.leasilycrm.signin.application.stores

import com.fstengineering.leasilycrm.signin.application.models.SignInResultReadModel

interface CorretorSessionStore {
    suspend fun storeSignedInCorretor(signInResult: SignInResultReadModel)
}
