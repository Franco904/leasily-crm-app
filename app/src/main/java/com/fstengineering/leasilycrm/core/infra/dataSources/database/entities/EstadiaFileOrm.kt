package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "estadia_files",
    foreignKeys = [
        ForeignKey(
            entity = EstadiaOrm::class,
            parentColumns = ["id"],
            childColumns = ["estadia_id"],
        ),
    ],
    indices = [Index("estadia_id")],
)
data class EstadiaFileOrm(
    @PrimaryKey(autoGenerate = true) val id: Long?,
    @ColumnInfo(name = "estadia_file_uri") val estadiaFileUri: String,
    @ColumnInfo(name = "estadia_file_name") val estadiaFileName: String,
    @ColumnInfo(name = "estadia_id") val estadiaId: Long,
)
