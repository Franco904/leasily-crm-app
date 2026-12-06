package com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.toDomainErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.valueObjects.PeriodoOcupadoPeriod
import kotlinx.collections.immutable.toPersistentList

class PeriodoIndisponivel private constructor(
    val id: Long?,
    val createDateTime: AppDateTime?,
    val imovelId: Long,
    val period: PeriodoOcupadoPeriod,
    val observations: String?,
) {
    companion object {
        fun parse(
            id: Long?,
            createDateTime: AppDateTime?,
            imovelId: Long?,
            checkInDateTime: AppDateTime?,
            checkOutDateTime: AppDateTime?,
            observations: String?,
        ): AppResult<PeriodoIndisponivel> {
            val errors = mutableListOf<DomainError>()

            if (imovelId == null) errors.add(DomainError.EstadiaImovel.Required)

            val period = when {
                checkInDateTime == null || checkOutDateTime == null -> {
                    errors.add(DomainError.EstadiaPeriod.Required)
                    null
                }

                else -> {
                    PeriodoOcupadoPeriod.parse(
                        checkInDateTime = checkInDateTime.withHourMinute(12, 0),
                        checkOutDateTime = checkOutDateTime.withHourMinute(12, 0),
                    )
                }
            }
                ?.fold(onError = { errors.addAll(it.toDomainErrors()); null }, onSuccess = { it })

            if (errors.isNotEmpty() || imovelId == null || period == null) {
                return AppResult.Error(ValidationErrors(errors.toPersistentList()))
            }

            val parsed = PeriodoIndisponivel(
                id = id,
                createDateTime = createDateTime,
                imovelId = imovelId,
                period = period,
                observations = observations,
            )

            return AppResult.Success(data = parsed)
        }
    }
}
