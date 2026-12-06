package com.fstengineering.leasilycrm.core.presentation.models

data class ClienteUiState(
    val id: Long,
    val name: String,
    val city: String?,
    val hospedesCount: Int? = null,
    val hasUnfinishedAtendimento: Boolean = false,
    val hasUnfinishedEstadia: Boolean = false,
)
