package com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.toDomainErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.Amount
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.Quantidade
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.valueObjects.PeriodoOcupadoPeriod
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList

class Estadia private constructor(
    val id: Long?,
    val createDateTime: AppDateTime?,
    val imovelId: Long,
    val period: PeriodoOcupadoPeriod,
    val observations: String?,
    val clienteId: Long,
    val vehicleMake: String?,
    val vehicleColor: String?,
    val vehicleLicensePlate: String?,
    val guestsCount: Quantidade,
    val isAutoCheckIn: Boolean,
    val isAutoCheckOut: Boolean,
    val totalPrice: Amount?,
    val commission: Amount,
    val files: ImmutableList<EstadiaFile>,
) {
    companion object {
        fun parse(
            id: Long?,
            createDateTime: AppDateTime?,
            imovelId: Long?,
            clienteId: Long?,
            vehicleMake: String?,
            vehicleColor: String?,
            vehicleLicensePlate: String?,
            guests: Int,
            checkInDateTime: AppDateTime?,
            checkInTime: Pair<Int?, Int?>,
            checkOutDateTime: AppDateTime?,
            checkOutTime: Pair<Int?, Int?>,
            isAutoCheckIn: Boolean,
            isAutoCheckOut: Boolean,
            totalPrice: AppDecimal?,
            commission: AppDecimal?,
            files: ImmutableList<AppResult<EstadiaFile>>,
            observations: String?,
        ): AppResult<Estadia> {
            val errors = mutableListOf<DomainError>()
            val parsedFiles = files.mapNotNull { file ->
                file.fold(
                    onError = { errors.addAll(it.toDomainErrors()); null },
                    onSuccess = { it },
                )
            }

            if (imovelId == null) errors.add(DomainError.EstadiaImovel.Required)
            if (clienteId == null) errors.add(DomainError.EstadiaCliente.Required)

            val (checkInTimeHour, checkInTimeMinute) = checkInTime
            val (checkOutTimeHour, checkOutTimeMinute) = checkOutTime

            val period = when {
                checkInDateTime == null || checkOutDateTime == null -> {
                    errors.add(DomainError.EstadiaPeriod.Required)
                    null
                }

                checkInTimeHour == null || checkInTimeMinute == null -> {
                    errors.add(DomainError.EstadiaCheckInTime.Required)
                    null
                }

                checkOutTimeHour == null || checkOutTimeMinute == null -> {
                    errors.add(DomainError.EstadiaCheckOutTime.Required)
                    null
                }

                else -> {
                    PeriodoOcupadoPeriod.parse(
                        checkInDateTime = checkInDateTime.withHourMinute(
                            hour = checkInTimeHour,
                            minute = checkInTimeMinute,
                        ),
                        checkOutDateTime = checkOutDateTime.withHourMinute(
                            hour = checkOutTimeHour,
                            minute = checkOutTimeMinute,
                        ),
                    )
                }
            }
                ?.fold(onError = { errors.addAll(it.toDomainErrors()); null }, onSuccess = { it })

            if (commission == null) errors.add(DomainError.EstadiaCommission.Required)

            if (
                errors.isNotEmpty() ||
                imovelId == null ||
                clienteId == null ||
                period == null ||
                commission == null
            ) {
                return AppResult.Error(ValidationErrors(errors.toPersistentList()))
            }

            val parsed = Estadia(
                id = id,
                createDateTime = createDateTime,
                imovelId = imovelId,
                clienteId = clienteId,
                vehicleMake = vehicleMake,
                vehicleColor = vehicleColor,
                vehicleLicensePlate = vehicleLicensePlate,
                guestsCount = Quantidade.of(guests),
                period = period,
                isAutoCheckIn = isAutoCheckIn,
                isAutoCheckOut = isAutoCheckOut,
                totalPrice = totalPrice?.let { Amount.of(it) },
                commission = Amount.of(commission),
                files = parsedFiles.toPersistentList(),
                observations = observations,
            )

            return AppResult.Success(data = parsed)
        }
    }
}
