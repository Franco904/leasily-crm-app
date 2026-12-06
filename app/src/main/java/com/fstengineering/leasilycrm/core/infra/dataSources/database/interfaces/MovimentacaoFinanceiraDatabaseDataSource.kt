package com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces

import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.MovimentacaoFinanceiraOrm

interface MovimentacaoFinanceiraDatabaseDataSource {
    suspend fun insertOrUpdate(movimentacaoFinanceira: MovimentacaoFinanceiraOrm)
}
