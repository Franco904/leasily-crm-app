package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "stay_files",
    foreignKeys = [
        ForeignKey(
            entity = EstadiaOrm::class,
            parentColumns = ["id"],
            childColumns = ["stay_id"],
        ),
    ],
    indices = [Index("stay_id")],
)
data class EstadiaFileOrm(
    @PrimaryKey(autoGenerate = true) val id: Long?,
    @ColumnInfo(name = "stay_file_uri") val estadiaFileUri: String,
    @ColumnInfo(name = "stay_file_name") val estadiaFileName: String,
    @ColumnInfo(name = "stay_id") val estadiaId: Long,
)
