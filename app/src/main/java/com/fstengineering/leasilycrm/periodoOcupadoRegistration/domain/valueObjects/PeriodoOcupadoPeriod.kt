package com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.valueObjects

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import kotlinx.collections.immutable.toPersistentList

class PeriodoOcupadoPeriod private constructor(
    val checkInDateTime: AppDateTime,
    val checkOutDateTime: AppDateTime,
) {
    fun overlaps(other: PeriodoOcupadoPeriod): Boolean {
        return checkInDateTime < other.checkOutDateTime && checkOutDateTime > other.checkInDateTime
    }

    companion object {
        fun parse(
            checkInDateTime: AppDateTime,
            checkOutDateTime: AppDateTime,
        ): AppResult<PeriodoOcupadoPeriod> {
            val errors = mutableListOf<DomainError.EstadiaPeriod>()

            if (checkInDateTime.isSameDayAs(checkOutDateTime)) {
                errors.add(DomainError.EstadiaPeriod.StartAndEndDatesAreTheSame)
            }

            if (checkInDateTime.isAfterDayOf(checkOutDateTime)) {
                errors.add(DomainError.EstadiaPeriod.StartDateIsAfterEndDate)
            }

            if (errors.isNotEmpty()) return AppResult.Error(ValidationErrors(errors.toPersistentList()))

            val parsed = PeriodoOcupadoPeriod(
                checkInDateTime = checkInDateTime,
                checkOutDateTime = checkOutDateTime,
            )

            return AppResult.Success(data = parsed)
        }
    }
}
