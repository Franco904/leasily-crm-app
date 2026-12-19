package com.fstengineering.leasilycrm.testUtils.fakes

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.imovelDetails.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.testUtils.faker
import kotlinx.collections.immutable.persistentListOf

fun createFakeImovelReadModel(
    taxaLimpeza: AppDecimal? = null,
    hasTaxaLimpezaIncluded: Boolean = false,
) = ImovelReadModel(
    id = faker.random.nextLong(bound = 9999),
    type = ImovelType.Apartment,
    neighborhood = faker.random.nextUUID(),
    streetAddress = faker.random.nextUUID(),
    cepPostalCode = null,
    number = null,
    addressLine2 = null,
    parkingSpotNumber = null,
    parkingBasementLevelNumber = null,
    hobbyBoxNumber = null,
    bedroomsCount = 0,
    enSuitesCount = 0,
    doubleBedsCount = 0,
    singleBedsCount = 0,
    bathroomsCount = 0,
    parkingSpotsCount = 0,
    airConditionersCount = 0,
    maxHospedesCount = 0,
    seaProximityTypeId = null,
    distanceToSea = null,
    includedItems = null,
    hasIncludedItems = false,
    characteristics = persistentListOf(),
    taxaLimpeza = taxaLimpeza,
    hasTaxaLimpezaIncluded = hasTaxaLimpezaIncluded,
    prices = persistentListOf(),
    files = persistentListOf(),
    observations = null,
)
