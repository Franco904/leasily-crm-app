package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers.toIntervals
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ClienteQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.services.ImovelOccupiedDatesService
import kotlinx.collections.immutable.persistentListOf

class ReadEstadiaUseCase(
    private val periodoOcupadoQueryRepository: PeriodoOcupadoQueryRepository,
    private val imovelQueryRepository: ImovelQueryRepository,
    private val clienteQueryRepository: ClienteQueryRepository,
) {
    suspend operator fun invoke(
        estadiaId: Long?,
    ): AppResult<EstadiaReadModel> {
        val estadiaRaw = estadiaId?.let {
            periodoOcupadoQueryRepository.getEstadiaById(estadiaId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedEstadia -> storedEstadia },
                )
        }

        val imovel = estadiaRaw?.imovelId?.let {
            imovelQueryRepository.getById(estadiaRaw.imovelId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedImovel -> storedImovel },
                )
        }

        val imovelPeriodosOcupados = imovel?.id?.let { imovelId ->
            periodoOcupadoQueryRepository.getPeriodosOcupadosByImovelId(imovelId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { it },
                )
        } ?: persistentListOf()

        val imovelOccupiedDates = ImovelOccupiedDatesService.getOccupiedDates(
            periodosOcupados = imovelPeriodosOcupados.toIntervals(),
            estadiaToEditId = estadiaId,
        )

        val cliente = estadiaRaw?.clienteId?.let {
            clienteQueryRepository.getById(estadiaRaw.clienteId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedCliente -> storedCliente },
                )
        }

        val updatedReadModel = EstadiaReadModel.create(
            estadiaRaw = estadiaRaw,
            imovel = imovel?.copy(occupiedDates = imovelOccupiedDates),
            cliente = cliente,
        )

        return AppResult.Success(data = updatedReadModel)
    }
}
