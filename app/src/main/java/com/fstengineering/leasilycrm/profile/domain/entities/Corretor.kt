package com.fstengineering.leasilycrm.profile.domain.entities

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.toDomainErrors
import com.fstengineering.leasilycrm.profile.domain.valueObjects.Creci
import kotlinx.collections.immutable.toPersistentList

class Corretor private constructor(val creci: Creci?) {
    companion object {
        fun parse(creciNumber: String?): AppResult<Corretor> {
            val errors = mutableListOf<DomainError>()

            val creci = creciNumber?.let { Creci.parse(it) }
                ?.fold(onError = { errors.addAll(it.toDomainErrors()); null }, onSuccess = { it })

            if (errors.isNotEmpty()) return AppResult.Error(ValidationErrors(errors.toPersistentList()))

            val parsed = Corretor(creci = creci)

            return AppResult.Success(data = parsed)
        }
    }
}
