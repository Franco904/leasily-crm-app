package com.fstengineering.leasilycrm.clienteDetails.presentation.mappers

import com.fstengineering.leasilycrm.clienteDetails.application.models.AtendimentoReadModel
import com.fstengineering.leasilycrm.clienteDetails.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.clienteDetails.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.clienteDetails.application.models.ImovelEnviadoReadModel
import com.fstengineering.leasilycrm.clienteDetails.application.models.InteracaoReadModel
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.AtendimentoUiState
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.ClienteDetailsUiState
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.ClienteHistoryItemUiState
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.InteracaoUiState
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppYearMonth
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap

fun ClienteReadModel.toClienteDetailsUiState(): ClienteDetailsUiState.Loaded {
    val currentEstadiaId = estadias.find { !it.isCheckOutDone }?.id

    val allAtendimentosUiState = atendimentos.map { it.toUiState() }.toPersistentList()
    val currentAtendimento = allAtendimentosUiState.find { !it.isFinished }
    val pastAtendimentos = allAtendimentosUiState.filter { it.isFinished }.toPersistentList()

    val historyByYear = buildHistory(
        atendimentos = pastAtendimentos,
        estadias = estadias,
    )

    return ClienteDetailsUiState.Loaded(
        id = id,
        tag = tag,
        name = name,
        city = city,
        identityDocument = identityDocument,
        phone = phone,
        email = email,
        origemContato = origemContato,
        observations = observations,
        isLead = isLead,
        isOld = isOld,
        currentEstadiaId = currentEstadiaId,
        currentAtendimento = currentAtendimento,
        pastAtendimentos = pastAtendimentos,
        historyByYear = historyByYear,
    )
}

private fun buildHistory(
    atendimentos: ImmutableList<AtendimentoUiState>,
    estadias: List<EstadiaReadModel>,
): ImmutableMap<Int, ImmutableList<ClienteHistoryItemUiState>> {
    val atendimentoItems = atendimentos.map {
        ClienteHistoryItemUiState(
            id = it.id,
            isAtendimento = true,
            dateTime = it.updateDateTime,
        )
    }

    val estadiaItems = estadias
        .filter { it.isCheckOutDone }
        .map {
            ClienteHistoryItemUiState(
                id = it.id,
                isAtendimento = false,
                dateTime = it.checkInDateTime,
            )
        }

    return (atendimentoItems + estadiaItems)
        .sortedByDescending { it.dateTime }
        .groupBy { it.dateTime.year }
        .mapValues { (_, items) -> items.toPersistentList() }
        .toPersistentMap()
}

private fun AtendimentoReadModel.toUiState(): AtendimentoUiState {
    val sortedInteracoes = interacoes
        .map { it.toUiState() }
        .sortedByDescending { it.date }
        .groupBy { interacao ->
            AppYearMonth.of(
                year = interacao.date.year,
                month = interacao.date.month,
            )
        }
        .mapValues { (_, interacoes) -> interacoes.toPersistentList() }
        .toPersistentMap()

    val sortedImoveisEnviados = imoveisEnviados
        .map { it.toUiState() }
        .toPersistentList()

    return AtendimentoUiState(
        id = id,
        updateDateTime = updateDateTime,
        searchingStartDate = preferredStartDate,
        searchingEndDate = preferredEndDate,
        hasFlexibilityForPeriod = hasFlexibilityForPeriod,
        maxAcceptedDiaria = maxAcceptedDiaria,
        qtAdultHospedes = adultsCount ?: 0,
        qtKidHospedes = kidsCount ?: 0,
        qtBabyHospedes = babiesCount ?: 0,
        qtAnimalHospedes = animalsCount ?: 0,
        qtBedrooms = bedroomsCount ?: 0,
        qtEnSuites = enSuitesCount ?: 0,
        qtDoubleBeds = doubleBedsCount ?: 0,
        qtSingleBeds = singleBedsCount ?: 0,
        qtBathrooms = bathroomsCount ?: 0,
        qtParkingSpots = parkingSpotsCount ?: 0,
        preferredSeaProximityTypeId = preferredSeaProximityTypeId,
        distanceToSea = preferredDistanceToSea,
        preferredNeighborhoods = preferredNeighborhoods,
        preferredImovelCharacteristics = preferredImovelCharacteristics,
        observations = observations,
        lastImovelEnviado = sortedImoveisEnviados.firstOrNull(),
        imoveisEnviados = sortedImoveisEnviados,
        lastInteracao = sortedInteracoes.values.flatten().firstOrNull(),
        interacoesByMonth = sortedInteracoes,
        isFinished = isFinished,
    )
}

private fun InteracaoReadModel.toUiState() = InteracaoUiState(
    id = id,
    date = date,
    title = title,
    description = description,
)

private fun ImovelEnviadoReadModel.toUiState(): ImovelCardUiState {
    val streetAddressAndNumber = buildString {
        append(streetAddress)
        if (number != null) append(", $number")
    }

    return ImovelCardUiState(
        id = id,
        mainPictureUriString = mainPictureUriString,
        neighborhood = neighborhood,
        streetAddressAndNumber = streetAddressAndNumber,
        type = type,
    )
}
