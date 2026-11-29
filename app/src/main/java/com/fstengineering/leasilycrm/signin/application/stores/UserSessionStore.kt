package com.fstengineering.leasilycrm.signin.application.stores

import com.fstengineering.leasilycrm.signin.application.models.SignInResultReadModel

interface UserSessionStore {
    suspend fun storeSignedInUser(signInResult: SignInResultReadModel)
}
