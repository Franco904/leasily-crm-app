package com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds

import androidx.room.ColumnInfo

data class EstadiaCheckInCheckOutCountsProjection(
    @ColumnInfo(name = "estadias_able_to_check_in_count") val estadiasAbleToCheckInCount: Int,
    @ColumnInfo(name = "estadias_able_to_check_out_count") val estadiasAbleToCheckOutCount: Int,
)
