package com.fstengineering.leasilycrm.core.application.models

data class RegisterCheckOutCommand(
    val stayId: Long,
    val tenantId: Long?,
)
