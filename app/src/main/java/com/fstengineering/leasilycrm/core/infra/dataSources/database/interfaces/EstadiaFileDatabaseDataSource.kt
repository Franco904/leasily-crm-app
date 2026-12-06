package com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces

import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm

interface EstadiaFileDatabaseDataSource {
    suspend fun insertOrUpdate(estadiaFile: EstadiaFileOrm)
}
