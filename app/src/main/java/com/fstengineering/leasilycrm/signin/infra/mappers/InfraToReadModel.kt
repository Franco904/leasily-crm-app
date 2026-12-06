package com.fstengineering.leasilycrm.signin.infra.mappers

import com.fstengineering.leasilycrm.BuildConfig
import com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor.SignInCorretorResponseDto
import com.fstengineering.leasilycrm.signin.application.models.SignInResultReadModel

fun SignInCorretorResponseDto.toSignInResultReadModel() = SignInResultReadModel(
    remoteId = id,
    name = name,
    creci = creciNumber,
    profilePictureUrl = profilePictureUrl,
    contractVersion = BuildConfig.CONTRACT_VERSION,
)
