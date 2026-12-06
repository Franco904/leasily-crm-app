package com.fstengineering.leasilycrm.signin.infra.gateways

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.SignInRequestDto
import com.fstengineering.leasilycrm.signin.application.gateways.CorretorSessionGateway
import com.fstengineering.leasilycrm.signin.application.models.SignInResultReadModel
import com.fstengineering.leasilycrm.signin.infra.mappers.toSignInResultReadModel

class CorretorSessionGatewayImpl(
    private val remoteDataSource: CorretorApi,
) : CorretorSessionGateway {
    override suspend fun signIn(idToken: String): AppResult<SignInResultReadModel> {
        val signInRequestDto = SignInRequestDto(idToken = idToken)
        val signInResponseDto = remoteDataSource.signIn(signInRequestDto = signInRequestDto)
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { responseDto -> responseDto }
            )

        return AppResult.Success(data = signInResponseDto.toSignInResultReadModel())
    }
}
