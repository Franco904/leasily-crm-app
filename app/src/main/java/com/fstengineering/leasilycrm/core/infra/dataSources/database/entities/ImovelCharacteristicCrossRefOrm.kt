package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "imovel_characteristics",
    primaryKeys = ["imovel_id", "imovel_characteristic_id"],
    foreignKeys = [
        ForeignKey(
            entity = ImovelOrm::class,
            parentColumns = ["id"],
            childColumns = ["imovel_id"],
        ),
    ],
)
data class ImovelCharacteristicCrossRefOrm(
    @ColumnInfo(name = "imovel_id") val imovelId: Long,
    @ColumnInfo(name = "imovel_characteristic_id") val imovelCharacteristicId: Long,
)
