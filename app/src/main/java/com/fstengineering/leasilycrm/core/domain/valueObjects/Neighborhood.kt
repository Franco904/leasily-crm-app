package com.fstengineering.leasilycrm.core.domain.valueObjects

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError

class Neighborhood private constructor(val value: String) {
    companion object {
        fun parse(neighborhood: String?): AppResult<Neighborhood> {
            if (neighborhood.isNullOrBlank()) {
                return AppResult.Error(DomainError.Neighborhood.Required)
            }

            return AppResult.Success(Neighborhood(neighborhood))
        }
    }
}
