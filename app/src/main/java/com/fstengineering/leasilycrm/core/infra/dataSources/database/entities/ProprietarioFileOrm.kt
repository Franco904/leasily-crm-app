package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "proprietario_files",
    foreignKeys = [
        ForeignKey(
            entity = ProprietarioOrm::class,
            parentColumns = ["id"],
            childColumns = ["proprietario_id"],
        ),
    ],
    indices = [Index("proprietario_id")],
)
data class ProprietarioFileOrm(
    @PrimaryKey(autoGenerate = true) val id: Long?,
    @ColumnInfo(name = "proprietario_file_uri") val proprietarioFileUri: String,
    @ColumnInfo(name = "proprietario_file_name") val proprietarioFileName: String,
    @ColumnInfo(name = "proprietario_id") val proprietarioId: Long,
)
