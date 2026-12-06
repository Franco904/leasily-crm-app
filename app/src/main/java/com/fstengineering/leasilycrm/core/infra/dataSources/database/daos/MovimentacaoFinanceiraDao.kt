package com.fstengineering.leasilycrm.core.infra.dataSources.database.daos

import androidx.room.Dao
import androidx.room.Upsert
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.MovimentacaoFinanceiraOrm

@Dao
interface MovimentacaoFinanceiraDao {
    @Upsert
    suspend fun insertOrUpdate(movimentacaoFinanceira: MovimentacaoFinanceiraOrm)
}
