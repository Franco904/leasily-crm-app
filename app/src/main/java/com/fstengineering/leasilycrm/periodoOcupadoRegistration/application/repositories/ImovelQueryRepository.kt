package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import kotlinx.collections.immutable.ImmutableList

interface ImovelQueryRepository {
    suspend fun getById(imovelId: Long): AppResult<ImovelReadModel>

    suspend fun getAll(
        matching: String?,
    ): AppResult<ImmutableList<ImovelReadModel>>
}
