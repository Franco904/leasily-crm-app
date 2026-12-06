package com.fstengineering.leasilycrm.imovelRegistration.infra.mappers

import com.fstengineering.leasilycrm.BuildConfig
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelSeaProximityType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelPictureOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelPriceOrm
import com.fstengineering.leasilycrm.imovelRegistration.domain.entities.Imovel
import com.fstengineering.leasilycrm.imovelRegistration.domain.entities.ImovelPicture
import com.fstengineering.leasilycrm.imovelRegistration.domain.entities.ImovelPrice

fun Imovel.toImovelOrm(now: AppDateTime): ImovelOrm {
    return ImovelOrm(
        id = id,
        createDateTime = createDateTime ?: now,
        updateDateTime = now,
        proprietarioId = proprietarioId,
        typeId = type.id,
        neighborhood = neighborhood,
        streetAddress = streetAddress,
        cepPostalCode = cepPostalCode,
        number = number,
        addressLine2 = addressLine2,
        parkingSpotNumber = parkingSpotNumber,
        parkingBasementLevelNumber = parkingBasementLevelNumber,
        hobbyBoxNumber = hobbyBoxNumber,
        bedrooms = bedroomsCount.value,
        enSuites = enSuitesCount.value,
        doubleBeds = doubleBedsCount.value,
        singleBeds = singleBedsCount.value,
        bathrooms = bathroomsCount.value,
        parkingSpots = parkingSpotsCount.value,
        airConditioners = airConditionersCount.value,
        maxHospedes = maxHospedesCount.value,
        seaProximityTypeId = seaProximityType?.id,
        distanceToSea = (seaProximityType as? ImovelSeaProximityType.DistanceToSea)?.distance,
        includedItems = includedItems,
        hasIncludedItems = hasIncludedItems,
        cleaningServiceTax = cleaningServiceTax,
        hasCleaningServiceIncluded = hasCleaningServiceIncluded,
        observations = observations,
        isDeleted = false,
        contractVersion = BuildConfig.CONTRACT_VERSION,
    )
}

fun ImovelPrice.toImovelPriceOrm(imovelId: Long): ImovelPriceOrm {
    return ImovelPriceOrm(
        id = id,
        startDate = period.startDate,
        endDate = period.endDate,
        amount = amount.value,
        imovelId = imovelId,
    )
}

fun ImovelPicture.toImovelPictureOrm(imovelId: Long): ImovelPictureOrm {
    return ImovelPictureOrm(
        id = id,
        imovelPictureUri = uriString,
        isMainPicture = isMainPicture,
        imovelId = imovelId,
    )
}
