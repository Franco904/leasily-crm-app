package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import kotlinx.collections.immutable.ImmutableList

interface ClienteQueryRepository {
    suspend fun getById(clienteId: Long): AppResult<ClienteReadModel>

    suspend fun getAllWithoutUpcomingEstadias(
        matching: String?,
        currentClienteId: Long?,
    ): AppResult<ImmutableList<ClienteReadModel>>
}
