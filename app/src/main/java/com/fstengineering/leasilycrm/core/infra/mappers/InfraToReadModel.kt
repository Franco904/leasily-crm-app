package com.fstengineering.leasilycrm.core.infra.mappers

import com.fstengineering.leasilycrm.core.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.core.application.models.PeriodoOcupadoNotificationReadModel
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoNotificationProjection
import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences

fun PeriodoOcupadoNotificationProjection.toReadModel() =
    PeriodoOcupadoNotificationReadModel(
        clienteName = clienteName,
        imovelType = ImovelType.fromId(imovelTypeId) ?: ImovelType.Apartment,
        proprietarioName = proprietarioName,
        hourMinute = if (isCheckInToday) checkInDateTime.toHourMinute() else checkOutDateTime.toHourMinute(),
        isCheckInToday = isCheckInToday,
        isCheckOutToday = isCheckOutToday,
    )

fun EncryptedPreferences.toCorretorReadModel(): CorretorReadModel =
    CorretorReadModel(
        name = name,
        creci = creciNumber,
        profilePictureUrl = profilePictureUrl,
    )
