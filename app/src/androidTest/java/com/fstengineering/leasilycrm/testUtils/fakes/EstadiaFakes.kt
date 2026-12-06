package com.fstengineering.leasilycrm.testUtils.fakes

import com.fstengineering.leasilycrm.core.domain.providers.SystemAppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.EstadiaFile
import com.fstengineering.leasilycrm.testUtils.faker
import kotlinx.collections.immutable.toPersistentList
import org.amshove.kluent.shouldBeInstanceOf
import java.math.BigDecimal

/**
 * Cria uma Estadia válida, de [checkIn] a três dias depois, com um arquivo para cada nome em
 * [fileNames].
 */
fun createFakeEstadia(
    imovelId: Long,
    clienteId: Long,
    id: Long? = null,
    checkIn: AppDateTime = SystemAppDateTimeProvider().now(),
    fileNames: List<String> = emptyList(),
    observations: String? = null,
): Estadia {
    val checkOut = checkIn.plusDays(3)

    return Estadia.parse(
        id = id,
        createDateTime = null,
        imovelId = imovelId,
        clienteId = clienteId,
        vehicleMake = null,
        vehicleColor = null,
        vehicleLicensePlate = null,
        guests = 2,
        checkInDateTime = checkIn,
        checkInTime = checkIn.hour to checkIn.minute,
        checkOutDateTime = checkOut,
        checkOutTime = checkOut.hour to checkOut.minute,
        isAutoCheckIn = false,
        isAutoCheckOut = false,
        totalPrice = null,
        commission = AppDecimal(BigDecimal("100")),
        files = fileNames
            .map { EstadiaFile.parse(uriString = "content://$it", name = it) }
            .toPersistentList(),
        observations = observations,
    ).shouldBeInstanceOf<AppResult.Success<*>>().data.shouldBeInstanceOf<Estadia>()
}

/** Salva uma Estadia pelo `EstadiaWriteDataSource` e devolve o seu id. */
suspend fun AppDatabase.saveFakeEstadia(
    imovelId: Long,
    clienteId: Long,
    id: Long = faker.random.nextLong(bound = Long.MAX_VALUE) + 1,
    checkIn: AppDateTime = SystemAppDateTimeProvider().now(),
    fileNames: List<String> = emptyList(),
    observations: String? = null,
): Long {
    val estadia = createFakeEstadia(imovelId, clienteId, id, checkIn, fileNames, observations)

    estadiaWriteDataSource().save(estadia).shouldBeInstanceOf<AppResult.Success<*>>()

    return id
}

/** Salva uma Estadia do Cliente com o [status] informado e devolve o seu id. */
suspend fun AppDatabase.insertFakeEstadia(
    clienteId: Long,
    imovelId: Long,
    status: StatusEstadia,
    checkIn: AppDateTime = SystemAppDateTimeProvider().now(),
): Long {
    val estadiaId = saveFakeEstadia(imovelId = imovelId, clienteId = clienteId, checkIn = checkIn)

    val result = when (status) {
        StatusEstadia.Upcoming -> estadiaSharedWriteDataSource().undoRegisterCheckIn(estadiaId)
        StatusEstadia.CheckInDone -> estadiaSharedWriteDataSource().registerCheckIn(estadiaId)
        StatusEstadia.CheckOutDone -> estadiaSharedWriteDataSource().registerCheckOut(estadiaId)
    }
    result.shouldBeInstanceOf<AppResult.Success<*>>()

    return estadiaId
}
