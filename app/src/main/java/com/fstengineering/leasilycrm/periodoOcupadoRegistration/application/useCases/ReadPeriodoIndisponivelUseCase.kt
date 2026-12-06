package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers.toPeriodoOcupadoIntervals
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoIndisponivelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.services.ImovelOccupiedDatesService
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource

class ReadPeriodoIndisponivelUseCase(
    private val periodoOcupadoRegistrationReadDataSource: PeriodoOcupadoRegistrationReadDataSource,
) {
    suspend operator fun invoke(
        periodoIndisponivelId: Long,
    ): AppResult<PeriodoIndisponivelReadModel> {
        val periodoIndisponivel = periodoOcupadoRegistrationReadDataSource
            .getPeriodoIndisponivel(periodoIndisponivelId)
            .fold(
                onError = { e -> return AppResult.Error(error = e) },
                onSuccess = { storedPeriodoIndisponivel -> storedPeriodoIndisponivel },
            )

        val periodosOcupados = periodoOcupadoRegistrationReadDataSource
            .getPeriodosOcupados(periodoIndisponivel.imovel.id)
            .fold(
                onError = { e -> return AppResult.Error(error = e) },
                onSuccess = { storedPeriodosOcupados -> storedPeriodosOcupados },
            )

        val imovelOccupiedDates = ImovelOccupiedDatesService.getOccupiedDates(
            periodosOcupados = periodosOcupados.toPeriodoOcupadoIntervals(),
            periodoOcupadoToEditId = periodoIndisponivelId,
        )

        return AppResult.Success(
            data = periodoIndisponivel.copy(
                imovel = periodoIndisponivel.imovel.copy(occupiedDates = imovelOccupiedDates),
            ),
        )
    }
}
