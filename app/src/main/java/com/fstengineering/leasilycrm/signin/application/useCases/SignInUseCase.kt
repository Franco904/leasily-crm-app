package com.fstengineering.leasilycrm.signin.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.SignInRequestDto
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage

class SignInUseCase(
    private val corretorApi: CorretorApi,
    private val corretorLocalStorage: CorretorLocalStorage,
) {
    suspend operator fun invoke(idToken: String): AppResult<Unit> {
        val signInResponseDto = corretorApi.signIn(
            signInRequestDto = SignInRequestDto(idToken = idToken),
        )
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { it },
            )

        return corretorLocalStorage.saveSignedIn(response = signInResponseDto)
            .onError { corretorLocalStorage.clearSession() }
    }
}
