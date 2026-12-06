package com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor

import kotlinx.serialization.Serializable

@Serializable
data class UpdateCorretorDto(
    val creciNumber: String? = null,
)
