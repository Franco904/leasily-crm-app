package com.fstengineering.leasilycrm.core.infra.dataSources.database.daos

import androidx.room.Dao
import androidx.room.Upsert
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm

@Dao
interface EstadiaFileDao {
    @Upsert
    suspend fun insertOrUpdate(estadiaFile: EstadiaFileOrm)
}
