package com.fstengineering.leasilycrm.core.infra.dataSources.database

import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.MovimentacaoFinanceiraDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.MovimentacaoFinanceiraOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.MovimentacaoFinanceiraDatabaseDataSource

class MovimentacaoFinanceiraDatabaseDataSourceImpl(
    private val dao: MovimentacaoFinanceiraDao,
) : MovimentacaoFinanceiraDatabaseDataSource {
    override suspend fun insertOrUpdate(
        movimentacaoFinanceira: MovimentacaoFinanceiraOrm,
    ) =
        dao.insertOrUpdate(movimentacaoFinanceira)
}
