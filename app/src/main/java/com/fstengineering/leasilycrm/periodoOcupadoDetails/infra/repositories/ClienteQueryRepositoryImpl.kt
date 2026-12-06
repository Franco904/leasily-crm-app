package com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.ClienteQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.dataSources.ClienteReadDataSource

class ClienteQueryRepositoryImpl(
    private val clienteReadDataSource: ClienteReadDataSource,
) : ClienteQueryRepository {
    override suspend fun getById(clienteId: Long): AppResult<ClienteReadModel> {
        return clienteReadDataSource.getCliente(clienteId = clienteId)
    }
}
