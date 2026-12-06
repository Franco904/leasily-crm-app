package com.fstengineering.leasilycrm.signin.application.gateways

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.signin.application.models.SignInResultReadModel

interface CorretorSessionGateway {
    suspend fun signIn(idToken: String): AppResult<SignInResultReadModel>
}
