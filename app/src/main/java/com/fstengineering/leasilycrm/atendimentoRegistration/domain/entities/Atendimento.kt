package com.fstengineering.leasilycrm.atendimentoRegistration.domain.entities

import com.fstengineering.leasilycrm.atendimentoRegistration.domain.valueObjects.AtendimentoPreferredPeriod
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.toDomainErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelCharacteristic
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelSeaProximityType
import com.fstengineering.leasilycrm.core.domain.valueObjects.Neighborhood
import com.fstengineering.leasilycrm.core.domain.valueObjects.Quantidade
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList

class Atendimento private constructor(
    val id: Long?,
    val clienteId: Long,
    val createDateTime: AppDateTime?,
    val preferredPeriod: AtendimentoPreferredPeriod?,
    val hasFlexibilityForPeriod: Boolean,
    val maxAcceptedNightlyRate: AppDecimal?,
    val adultsCount: Quantidade,
    val kidsCount: Quantidade,
    val babiesCount: Quantidade,
    val animalsCount: Quantidade,
    val bedroomsCount: Quantidade,
    val enSuitesCount: Quantidade,
    val doubleBedsCount: Quantidade,
    val singleBedsCount: Quantidade,
    val bathroomsCount: Quantidade,
    val parkingSpotsCount: Quantidade,
    val preferredSeaProximityType: ImovelSeaProximityType?,
    val preferredNeighborhoods: ImmutableList<String>,
    val preferredImovelCharacteristics: ImmutableList<ImovelCharacteristic>,
    val observations: String?,
    val imoveisEnviadosIds: ImmutableList<Long>,
    val interacoes: ImmutableList<Interacao>,
    val isFinished: Boolean,
) {
    companion object {
        fun parse(
            id: Long?,
            clienteId: Long?,
            createDateTime: AppDateTime?,
            preferredStartDate: AppDate?,
            preferredEndDate: AppDate?,
            hasFlexibilityForPeriod: Boolean,
            maxAcceptedNightlyRate: AppDecimal?,
            adultsCount: Int,
            kidsCount: Int,
            babiesCount: Int,
            animalsCount: Int,
            bedroomsCount: Int,
            enSuitesCount: Int,
            doubleBedsCount: Int,
            singleBedsCount: Int,
            bathroomsCount: Int,
            parkingSpotsCount: Int,
            preferredSeaProximityTypeId: Long?,
            preferredDistanceToSea: AppDecimal?,
            preferredNeighborhoods: ImmutableList<String>,
            preferredImovelCharacteristics: ImmutableList<ImovelCharacteristic>,
            observations: String?,
            imoveisEnviadosIds: ImmutableList<Long>,
            interacoes: ImmutableList<Interacao>,
            isFinished: Boolean,
        ): AppResult<Atendimento> {
            val errors = mutableListOf<DomainError>()

            if (clienteId == null) errors.add(DomainError.AtendimentoOtherFields.ClienteRequired)

            val preferredPeriod =
                if (preferredStartDate == null || preferredEndDate == null) null
                else AtendimentoPreferredPeriod.parse(
                    startDate = preferredStartDate,
                    endDate = preferredEndDate,
                )
                    .fold(
                        onError = { errors.addAll(it.toDomainErrors()); null },
                        onSuccess = { it })

            val preferredSeaProximityType = preferredSeaProximityTypeId?.let { typeId ->
                ImovelSeaProximityType.parse(typeId, distanceToSea = preferredDistanceToSea)
                    .fold(
                        onError = { errors.addAll(it.toDomainErrors()); null },
                        onSuccess = { it })
            }

            val isAnyNeighborhoodInvalid =
                preferredNeighborhoods.any { Neighborhood.parse(it) is AppResult.Error }
            if (isAnyNeighborhoodInvalid) errors.add(DomainError.Neighborhood.Required)

            if (errors.isNotEmpty() || clienteId == null) {
                return AppResult.Error(ValidationErrors(errors.toPersistentList()))
            }

            val parsed = Atendimento(
                id = id,
                createDateTime = createDateTime,
                preferredPeriod = preferredPeriod,
                hasFlexibilityForPeriod = hasFlexibilityForPeriod,
                maxAcceptedNightlyRate = maxAcceptedNightlyRate,
                adultsCount = Quantidade.of(adultsCount),
                kidsCount = Quantidade.of(kidsCount),
                babiesCount = Quantidade.of(babiesCount),
                animalsCount = Quantidade.of(animalsCount),
                bedroomsCount = Quantidade.of(bedroomsCount),
                enSuitesCount = Quantidade.of(enSuitesCount),
                doubleBedsCount = Quantidade.of(doubleBedsCount),
                singleBedsCount = Quantidade.of(singleBedsCount),
                bathroomsCount = Quantidade.of(bathroomsCount),
                parkingSpotsCount = Quantidade.of(parkingSpotsCount),
                preferredSeaProximityType = preferredSeaProximityType,
                isFinished = isFinished,
                preferredNeighborhoods = preferredNeighborhoods,
                preferredImovelCharacteristics = preferredImovelCharacteristics,
                observations = observations,
                imoveisEnviadosIds = imoveisEnviadosIds,
                interacoes = interacoes,
                clienteId = clienteId,
            )

            return AppResult.Success(data = parsed)
        }
    }
}
