package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds

import androidx.room.Embedded
import androidx.room.Relation
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm

data class EstadiaCompound(
    @Embedded val estadia: EstadiaOrm,
    @Relation(
        parentColumn = "id",
        entityColumn = "stay_id",
        entity = EstadiaFileOrm::class,
    )
    val files: List<EstadiaFileOrm>,
)
