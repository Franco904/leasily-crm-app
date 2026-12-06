package com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.dataSources

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.utils.asDatabaseFlowResult
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.mappers.toReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.projections.PeriodoOcupadoDetailsProjection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Leitura dos detalhes de um Período Ocupado: Estadia ou Período indisponível. */
@Dao
abstract class PeriodoOcupadoDetailsReadDataSource {
    /**
     * Observa o Período Ocupado não excluído com seus arquivos, Movimentações financeiras, Imóvel
     * e Cliente, lidos numa única transação, e emite de novo quando qualquer um deles muda. Emite
     * `null` quando o Período Ocupado não existe ou foi excluído.
     */
    fun watchPeriodoOcupado(periodoOcupadoId: Long): Flow<AppResult<PeriodoOcupadoReadModel?>> =
        observePeriodoOcupado(periodoOcupadoId)
            .map { projection -> projection?.toReadModel() }
            .asDatabaseFlowResult()

    @Transaction
    @Query(
        """
        SELECT
            id, imovel_id, cliente_id, vehicle_make, vehicle_color, vehicle_license_plate, guests,
            check_in_date_time, check_out_date_time, is_auto_check_in, is_auto_check_out,
            total_price, commission, observations, status
        FROM estadias
        WHERE id = :periodoOcupadoId AND is_deleted = 0
        """
    )
    protected abstract fun observePeriodoOcupado(
        periodoOcupadoId: Long,
    ): Flow<PeriodoOcupadoDetailsProjection?>
}
