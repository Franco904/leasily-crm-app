package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "atendimento_imovel_characteristics",
    primaryKeys = ["atendimento_id", "imovel_characteristic_id"],
    foreignKeys = [
        ForeignKey(
            entity = AtendimentoOrm::class,
            parentColumns = ["id"],
            childColumns = ["atendimento_id"],
        ),
    ],
)
data class AtendimentoImovelCharacteristicCrossRefOrm(
    @ColumnInfo(name = "atendimento_id") val atendimentoId: Long,
    @ColumnInfo(name = "imovel_characteristic_id") val imovelCharacteristicId: Long,
)
