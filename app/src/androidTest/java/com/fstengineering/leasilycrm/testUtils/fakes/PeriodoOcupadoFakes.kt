package com.fstengineering.leasilycrm.testUtils.fakes

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimal
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import java.time.LocalDateTime

/** Check-in padrão dos Períodos Ocupados fakes: fixo, para o teste comparar o instante exato. */
val fakePeriodoOcupadoCheckIn = AppDateTime(LocalDateTime.of(2030, 1, 10, 14, 30))

/**
 * Insere um Período Ocupado de 3 diárias a partir de [checkIn] e devolve o seu id: Estadia do
 * Cliente [clienteId] ou, com [clienteId] nulo, Período indisponível.
 */
suspend fun AppDatabase.insertFakePeriodoOcupado(
    imovelId: Long,
    clienteId: Long?,
    status: StatusEstadia = StatusEstadia.Upcoming,
    checkIn: AppDateTime = fakePeriodoOcupadoCheckIn,
    guests: Int? = null,
    observations: String? = null,
    vehicleMake: String? = null,
    vehicleColor: String? = null,
    vehicleLicensePlate: String? = null,
    totalPrice: Int? = null,
    commission: Int? = null,
): Long = estadiaDao().insertOrUpdate(
    EstadiaOrm(
        id = null,
        createDateTime = checkIn,
        updateDateTime = checkIn,
        vehicleMake = vehicleMake,
        vehicleColor = vehicleColor,
        vehicleLicensePlate = vehicleLicensePlate,
        guests = guests,
        checkInDateTime = checkIn,
        checkOutDateTime = checkIn.plusDays(3),
        isAutoCheckIn = null,
        isAutoCheckOut = null,
        totalPrice = totalPrice?.toDecimal(),
        commission = commission?.toDecimal(),
        observations = observations,
        isDeleted = false,
        status = status.id,
        imovelId = imovelId,
        clienteId = clienteId,
        contractVersion = 1,
    )
)
