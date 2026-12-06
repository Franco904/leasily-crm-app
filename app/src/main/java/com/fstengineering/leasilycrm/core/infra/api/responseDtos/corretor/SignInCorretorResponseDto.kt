package com.fstengineering.leasilycrm.core.infra.api.responseDtos.corretor

import kotlinx.serialization.Serializable

@Serializable
data class SignInCorretorResponseDto(
    val id: Long,
    val name: String,
    val creciNumber: String? = null,
    val profilePictureUrl: String,
)
