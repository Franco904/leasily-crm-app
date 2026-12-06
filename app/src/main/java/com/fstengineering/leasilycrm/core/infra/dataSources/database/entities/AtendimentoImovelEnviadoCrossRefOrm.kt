package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "atendimento_imoveis_enviados",
    primaryKeys = ["atendimento_id", "imovel_id"],
    foreignKeys = [
        ForeignKey(
            entity = AtendimentoOrm::class,
            parentColumns = ["id"],
            childColumns = ["atendimento_id"],
        ),
        ForeignKey(
            entity = ImovelOrm::class,
            parentColumns = ["id"],
            childColumns = ["imovel_id"],
        ),
    ],
    indices = [
        Index("imovel_id"),
    ],
)
data class AtendimentoImovelEnviadoCrossRefOrm(
    @ColumnInfo(name = "atendimento_id") val atendimentoId: Long,
    @ColumnInfo(name = "imovel_id") val imovelId: Long,
)
