package com.fstengineering.leasilycrm.core.infra.dataSources.database

import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.EstadiaFileDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaFileDatabaseDataSource

class EstadiaFileDatabaseDataSourceImpl(
    private val dao: EstadiaFileDao,
) : EstadiaFileDatabaseDataSource {
    override suspend fun insertOrUpdate(
        estadiaFile: EstadiaFileOrm,
    ) =
        dao.insertOrUpdate(estadiaFile)
}
