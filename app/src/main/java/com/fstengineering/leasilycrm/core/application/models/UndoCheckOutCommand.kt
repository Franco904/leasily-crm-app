package com.fstengineering.leasilycrm.core.application.models

data class UndoCheckOutCommand(
    val stayId: Long,
    val tenantId: Long?,
)
