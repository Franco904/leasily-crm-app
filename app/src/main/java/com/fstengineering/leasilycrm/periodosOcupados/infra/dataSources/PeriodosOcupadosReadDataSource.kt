package com.fstengineering.leasilycrm.periodosOcupados.infra.dataSources

import androidx.room.Dao
import androidx.room.Query
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.utils.asDatabaseFlowResult
import com.fstengineering.leasilycrm.periodosOcupados.application.models.PeriodoOcupadoListReadModel
import com.fstengineering.leasilycrm.periodosOcupados.infra.mappers.toReadModel
import com.fstengineering.leasilycrm.periodosOcupados.infra.projections.PeriodoOcupadoListProjection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Leitura da listagem de Períodos Ocupados: Estadias e Períodos indisponíveis. */
@Dao
abstract class PeriodosOcupadosReadDataSource {
    /**
     * Observa os Períodos Ocupados não excluídos, cada um com o nome do Cliente e o tipo e o bairro
     * do Imóvel quando existem e não foram excluídos. Sem ordem definida: quem lista ordena.
     */
    fun watchPeriodosOcupados(): Flow<AppResult<List<PeriodoOcupadoListReadModel>>> =
        observePeriodosOcupados()
            .map { projections -> projections.map { it.toReadModel() } }
            .asDatabaseFlowResult()

    @Query(
        """
        SELECT
            s.id,
            s.tenant_id,
            s.check_in_date_time,
            s.check_out_date_time,
            s.is_auto_check_in,
            s.is_auto_check_out,
            s.status,
            t.name AS tenant_name,
            p.property_type_id,
            p.neighborhood
        FROM stays s
        LEFT JOIN lead_tenants_read_view t ON s.tenant_id = t.id AND t.is_deleted = 0
        LEFT JOIN properties p ON s.property_id = p.id AND p.is_deleted = 0
        WHERE s.is_deleted = 0
        """
    )
    protected abstract fun observePeriodosOcupados(): Flow<List<PeriodoOcupadoListProjection>>
}
