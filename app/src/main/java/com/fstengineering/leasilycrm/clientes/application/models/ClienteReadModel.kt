package com.fstengineering.leasilycrm.clientes.application.models

data class ClienteReadModel(
    val id: Long,
    val name: String,
    val city: String?,
    val hasUnfinishedAtendimento: Boolean,
    val hospedesCount: Int?,
    val hasUnfinishedEstadia: Boolean,
    val currentEstadiaId: Long?,
)
