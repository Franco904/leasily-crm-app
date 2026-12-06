package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "atendimento_preferred_neighborhoods",
    foreignKeys = [
        ForeignKey(
            entity = AtendimentoOrm::class,
            parentColumns = ["id"],
            childColumns = ["atendimento_id"],
        )
    ],
    indices = [Index("atendimento_id")],
)
data class AtendimentoPreferredNeighborhoodOrm(
    @PrimaryKey val neighborhood: String,
    @ColumnInfo(name = "atendimento_id") val atendimentoId: Long,
)
