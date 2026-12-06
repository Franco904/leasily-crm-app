package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate

@Entity(
    tableName = "interacoes",
    foreignKeys = [
        ForeignKey(
            entity = AtendimentoOrm::class,
            parentColumns = ["id"],
            childColumns = ["atendimento_id"],
        ),
    ],
    indices = [Index("atendimento_id")],
)
data class InteracaoOrm(
    @PrimaryKey(autoGenerate = true) val id: Long?,
    val date: AppDate,
    val title: String,
    val description: String?,
    @ColumnInfo(name = "atendimento_id") val atendimentoId: Long,
)
