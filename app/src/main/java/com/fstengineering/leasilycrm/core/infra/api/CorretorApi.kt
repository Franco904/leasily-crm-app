package com.fstengineering.leasilycrm.core.infra.api

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.api.extensions.requestBackend
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.SignInRequestDto
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor.SignInCorretorResponseDto
import com.fstengineering.leasilycrm.core.infra.constants.SIGN_IN_ROUTE
import com.fstengineering.leasilycrm.core.infra.constants.SIGN_OUT_ROUTE
import com.fstengineering.leasilycrm.core.infra.constants.UPDATE_CORRETOR_ROUTE
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.http.HttpMethod

class CorretorApi(
    private val client: HttpClient,
) {
    suspend fun signIn(
        signInRequestDto: SignInRequestDto,
    ): AppResult<SignInCorretorResponseDto> {
        return client.requestBackend(
            url = SIGN_IN_ROUTE,
            method = HttpMethod.Post,
            body = signInRequestDto,
        )
            .fold(
                onError = { AppResult.Error(error = it) },
                onSuccess = { response -> AppResult.Success(data = response.body()) },
            )
    }

    suspend fun signOut(): AppResult<Unit> {
        return client.requestBackend(
            url = SIGN_OUT_ROUTE,
            method = HttpMethod.Get,
        )
            .fold(
                onError = { AppResult.Error(error = it) },
                onSuccess = { AppResult.Success(data = Unit) },
            )
    }

    suspend fun update(
        updateCorretorDto: UpdateCorretorDto,
    ): AppResult<Unit> {
        return client.requestBackend(
            url = UPDATE_CORRETOR_ROUTE,
            method = HttpMethod.Put,
            body = updateCorretorDto,
        )
            .fold(
                onError = { AppResult.Error(error = it) },
                onSuccess = { AppResult.Success(data = Unit) },
            )
    }
}
