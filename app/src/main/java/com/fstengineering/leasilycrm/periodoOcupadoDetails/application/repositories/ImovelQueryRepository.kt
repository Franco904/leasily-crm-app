package com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ImovelReadModel

interface ImovelQueryRepository {
    suspend fun getById(imovelId: Long): AppResult<ImovelReadModel>
}
