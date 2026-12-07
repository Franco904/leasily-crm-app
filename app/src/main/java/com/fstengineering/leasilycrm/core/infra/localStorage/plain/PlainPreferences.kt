package com.fstengineering.leasilycrm.core.infra.localStorage.plain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlainPreferences(
    val leadsOrderTypeId: Int? = null,
    @SerialName("tenantsOrderTypeId") val hospedesOrderTypeId: Int? = null,
    val mustNotShowCheckOutDialogAnymore: Boolean? = null,
    val isTodayCheckInCheckOutNotificationEnabled: Boolean? = null,
)
