package com.fstengineering.leasilycrm.core.infra.adapters

import androidx.room.withTransaction
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase

class DatabaseAdapter(
    private val db: AppDatabase,
) {
    /**
     * Executa [transactionBlock] numa transação: o `commit` só acontece se o bloco devolve
     * [AppResult.Success]. O [AppResult.Error] do bloco desfaz tudo o que ele escreveu e é o
     * resultado desta função.
     */
    suspend fun transaction(
        transactionBlock: suspend () -> AppResult<Unit>,
    ): AppResult<Unit> {
        val outcome = onDatabase {
            try {
                db.withTransaction {
                    val result = transactionBlock()

                    if (result is AppResult.Error) throw RollbackTransaction(result)

                    result
                }
            } catch (rollback: RollbackTransaction) {
                rollback.result
            }
        }

        return when (outcome) {
            is AppResult.Error -> outcome
            is AppResult.Success -> outcome.data
        }
    }

    private class RollbackTransaction(val result: AppResult.Error) : RuntimeException()
}
