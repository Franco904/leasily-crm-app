package com.fstengineering.leasilycrm.occupiedPeriods.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType

data class OccupiedPeriodListReadModel(
    val id: Long,
    val tenantId: Long?,
    val tenantName: String?,
    val imovelType: ImovelType?,
    val imovelNeighborhood: String?,
    val checkInDateTime: AppDateTime,
    val checkInHourMinute: Pair<Int, Int>,
    val checkOutDateTime: AppDateTime,
    val checkOutHourMinute: Pair<Int, Int>,
    val isAutoCheckIn: Boolean,
    val isAutoCheckOut: Boolean,
    val isCheckInDone: Boolean,
    val isCheckOutDone: Boolean,
) {
    val isUnavailablePeriod: Boolean get() = tenantId == null
}
