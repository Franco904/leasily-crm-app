package com.fstengineering.leasilycrm.signin.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.signin.application.gateways.CorretorSessionGateway
import com.fstengineering.leasilycrm.signin.application.stores.CorretorSessionStore

class SignInUseCase(
    private val corretorSessionGateway: CorretorSessionGateway,
    private val corretorSessionStore: CorretorSessionStore,
) {
    suspend operator fun invoke(idToken: String): AppResult<Unit> {
        val signInResultReadModel = corretorSessionGateway.signIn(idToken = idToken)
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { it },
            )

        corretorSessionStore.storeSignedInCorretor(signInResult = signInResultReadModel)

        return AppResult.Success(data = Unit)
    }
}
