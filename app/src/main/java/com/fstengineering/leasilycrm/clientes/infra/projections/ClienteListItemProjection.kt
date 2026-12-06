package com.fstengineering.leasilycrm.clientes.infra.projections

data class ClienteListItemProjection(
    val id: Long,
    val name: String,
    val city: String?,
    val hasUnfinishedAtendimento: Boolean,
    val hospedesCount: Int?,
    val hasUnfinishedEstadia: Boolean,
    val currentEstadiaId: Long?,
)
