package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers.toIntervals
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.services.ImovelOccupiedDatesService
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource

class ReadEstadiaUseCase(
    private val periodoOcupadoRegistrationReadDataSource: PeriodoOcupadoRegistrationReadDataSource,
) {
    suspend operator fun invoke(
        estadiaId: Long?,
    ): AppResult<EstadiaReadModel> {
        if (estadiaId == null) return AppResult.Success(data = newEstadia())

        val estadia = periodoOcupadoRegistrationReadDataSource.getEstadia(estadiaId)
            .fold(
                onError = { e -> return AppResult.Error(error = e) },
                onSuccess = { storedEstadia -> storedEstadia },
            )
        val imovel = estadia.imovel ?: return AppResult.Success(data = estadia)

        val periodosOcupados = periodoOcupadoRegistrationReadDataSource
            .getPeriodosOcupados(imovel.id)
            .fold(
                onError = { e -> return AppResult.Error(error = e) },
                onSuccess = { storedPeriodosOcupados -> storedPeriodosOcupados },
            )

        val imovelOccupiedDates = ImovelOccupiedDatesService.getOccupiedDates(
            periodosOcupados = periodosOcupados.toIntervals(),
            estadiaToEditId = estadiaId,
        )

        return AppResult.Success(
            data = estadia.copy(imovel = imovel.copy(occupiedDates = imovelOccupiedDates)),
        )
    }

    private fun newEstadia() = EstadiaReadModel(
        id = null,
        createDateTime = null,
        imovel = null,
        cliente = null,
        vehicleMake = null,
        vehicleColor = null,
        vehicleLicensePlate = null,
        guests = null,
        checkInDateTime = null,
        checkOutDateTime = null,
        isAutoCheckIn = null,
        isAutoCheckOut = null,
        totalPrice = null,
        commission = null,
        files = null,
        observations = null,
    )
}
