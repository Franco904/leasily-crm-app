package com.fstengineering.leasilycrm.signin.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.signin.application.gateways.UserSessionGateway
import com.fstengineering.leasilycrm.signin.application.stores.UserSessionStore

class SignInUseCase(
    private val userSessionGateway: UserSessionGateway,
    private val userSessionStore: UserSessionStore,
) {
    suspend operator fun invoke(idToken: String): AppResult<Unit> {
        val signInResultReadModel = userSessionGateway.signIn(idToken = idToken)
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { it },
            )

        userSessionStore.storeSignedInUser(signInResult = signInResultReadModel)

        return AppResult.Success(data = Unit)
    }
}
