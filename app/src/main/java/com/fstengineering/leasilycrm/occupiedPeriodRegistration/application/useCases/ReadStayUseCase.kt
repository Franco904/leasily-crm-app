package com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.mappers.toIntervals
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.models.StayReadModel
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.repositories.OccupiedPeriodQueryRepository
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.repositories.TenantQueryRepository
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.domain.services.ImovelOccupiedDatesService
import kotlinx.collections.immutable.persistentListOf

class ReadStayUseCase(
    private val occupiedPeriodQueryRepository: OccupiedPeriodQueryRepository,
    private val imovelQueryRepository: ImovelQueryRepository,
    private val tenantQueryRepository: TenantQueryRepository,
) {
    suspend operator fun invoke(
        stayId: Long?,
    ): AppResult<StayReadModel> {
        val stayRaw = stayId?.let {
            occupiedPeriodQueryRepository.getStayById(stayId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedStay -> storedStay },
                )
        }

        val imovel = stayRaw?.imovelId?.let {
            imovelQueryRepository.getById(stayRaw.imovelId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedImovel -> storedImovel },
                )
        }

        val imovelOccupiedPeriods = imovel?.id?.let { imovelId ->
            occupiedPeriodQueryRepository.getOccupiedPeriodsByImovelId(imovelId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { it },
                )
        } ?: persistentListOf()

        val imovelOccupiedDates = ImovelOccupiedDatesService.getOccupiedDates(
            occupiedPeriods = imovelOccupiedPeriods.toIntervals(),
            stayToEditId = stayId,
        )

        val tenant = stayRaw?.tenantId?.let {
            tenantQueryRepository.getById(stayRaw.tenantId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedTenant -> storedTenant },
                )
        }

        val updatedReadModel = StayReadModel.create(
            stayRaw = stayRaw,
            imovel = imovel?.copy(occupiedDates = imovelOccupiedDates),
            tenant = tenant,
        )

        return AppResult.Success(data = updatedReadModel)
    }
}
