package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ClienteQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ClienteReadDataSource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList

class ClienteQueryRepositoryImpl(
    private val clienteReadDataSource: ClienteReadDataSource,
) : ClienteQueryRepository {
    override suspend fun getById(clienteId: Long): AppResult<ClienteReadModel> {
        return clienteReadDataSource.getCliente(clienteId = clienteId)
    }

    override suspend fun getAllWithoutUpcomingEstadias(
        matching: String?,
        currentClienteId: Long?,
    ): AppResult<ImmutableList<ClienteReadModel>> {
        return clienteReadDataSource.getClientesWithoutEstadiaAtiva(
            matching = matching,
            currentClienteId = currentClienteId,
        ).fold(
            onError = { AppResult.Error(error = it) },
            onSuccess = { AppResult.Success(data = it.toPersistentList()) },
        )
    }
}
