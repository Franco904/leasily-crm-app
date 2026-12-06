package com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ClienteReadModel

interface ClienteQueryRepository {
    suspend fun getById(clienteId: Long): AppResult<ClienteReadModel>
}
