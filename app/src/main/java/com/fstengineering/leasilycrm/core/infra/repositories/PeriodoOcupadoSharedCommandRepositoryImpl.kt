package com.fstengineering.leasilycrm.core.infra.repositories

import com.fstengineering.leasilycrm.core.application.repositories.PeriodoOcupadoSharedCommandRepository
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.infra.adapters.DatabaseAdapter
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences

class PeriodoOcupadoSharedCommandRepositoryImpl(
    private val databaseAdapter: DatabaseAdapter,
    private val periodoOcupadoDatabaseDataSource: EstadiaDatabaseDataSource,
    private val plainLocalStorage: LocalStorage<PlainPreferences>,
) : PeriodoOcupadoSharedCommandRepository {
    override suspend fun delete(id: Long): AppResult<Unit> {
        return databaseAdapter.transaction {
            periodoOcupadoDatabaseDataSource.delete(id)
        }
    }

    override suspend fun registerCheckIn(id: Long): AppResult<Unit> {
        return databaseAdapter.transaction {
            periodoOcupadoDatabaseDataSource.updateStatus(
                id = id,
                status = StatusEstadia.CheckInDone.id,
            )
        }
    }

    override suspend fun undoRegisterCheckIn(id: Long): AppResult<Unit> {
        return databaseAdapter.transaction {
            periodoOcupadoDatabaseDataSource.updateStatus(id = id, status = StatusEstadia.Upcoming.id)
        }
    }

    override suspend fun registerCheckOut(id: Long): AppResult<Unit> {
        return databaseAdapter.transaction {
            periodoOcupadoDatabaseDataSource.updateStatus(
                id = id,
                status = StatusEstadia.CheckOutDone.id,
            )
        }
    }

    override suspend fun undoRegisterCheckOut(id: Long): AppResult<Unit> {
        return databaseAdapter.transaction {
            periodoOcupadoDatabaseDataSource.updateStatus(
                id = id,
                status = StatusEstadia.CheckInDone.id,
            )
        }
    }

    override suspend fun setMustNotShowCheckOutDialogAnymore(
        mustNotShowCheckOutDialogAnymore: Boolean,
    ): AppResult<Unit> {
        return plainLocalStorage.savePreferences { prefs ->
            prefs.copy(mustNotShowCheckOutDialogAnymore = mustNotShowCheckOutDialogAnymore)
        }
    }
}
