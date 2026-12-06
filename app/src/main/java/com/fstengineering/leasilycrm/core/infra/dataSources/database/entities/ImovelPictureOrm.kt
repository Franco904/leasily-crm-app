package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "imovel_pictures",
    foreignKeys = [
        ForeignKey(
            entity = ImovelOrm::class,
            parentColumns = ["id"],
            childColumns = ["imovel_id"],
        ),
    ],
    indices = [Index("imovel_id")],
)
data class ImovelPictureOrm(
    @PrimaryKey(autoGenerate = true) val id: Long?,
    @ColumnInfo(name = "imovel_picture_uri") val imovelPictureUri: String,
    @ColumnInfo(name = "is_main_picture") val isMainPicture: Boolean,
    @ColumnInfo(name = "imovel_id") val imovelId: Long,
)
