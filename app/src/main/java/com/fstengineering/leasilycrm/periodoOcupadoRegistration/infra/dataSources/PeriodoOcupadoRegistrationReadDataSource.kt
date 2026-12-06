package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoIndisponivelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.EstadiaRegistrationProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoIndisponivelRegistrationProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoOcupadoProjection

/**
 * Leitura do cadastro de Período Ocupado: a Estadia ou o Período indisponível a editar e os
 * períodos do Imóvel.
 */
@Dao
abstract class PeriodoOcupadoRegistrationReadDataSource {
    /**
     * Busca a Estadia não excluída com arquivos, Imóvel com a foto principal e Cliente, lidos numa
     * única transação; falha quando a Estadia não existe ou quando o Imóvel ou o Cliente dela foi
     * excluído.
     */
    suspend fun getEstadia(estadiaId: Long): AppResult<EstadiaReadModel> =
        onDatabase { requireNotNull(selectEstadia(estadiaId)).toReadModel() }

    /**
     * Lista os Períodos Ocupados não excluídos do Imóvel (Estadias e Períodos indisponíveis), em
     * ordem de check-in.
     */
    suspend fun getPeriodosOcupados(imovelId: Long): AppResult<List<PeriodoOcupadoReadModel>> =
        onDatabase { selectPeriodosOcupados(imovelId).map { it.toReadModel() } }

    /**
     * Busca o Período indisponível não excluído com o Imóvel e a foto principal, lidos numa única
     * transação; falha quando o Período indisponível não existe ou quando o Imóvel dele foi
     * excluído.
     */
    suspend fun getPeriodoIndisponivel(
        periodoIndisponivelId: Long,
    ): AppResult<PeriodoIndisponivelReadModel> =
        onDatabase { requireNotNull(selectPeriodoIndisponivel(periodoIndisponivelId)).toReadModel() }

    @Transaction
    @Query("SELECT * FROM estadias WHERE id = :estadiaId AND is_deleted = 0")
    protected abstract suspend fun selectEstadia(estadiaId: Long): EstadiaRegistrationProjection?

    @Query(
        """
        SELECT
            id AS estadiaId,
            check_in_date_time AS checkInDateTime,
            check_out_date_time AS checkOutDateTime
        FROM estadias
        WHERE imovel_id = :imovelId AND is_deleted = 0
        ORDER BY check_in_date_time
        """
    )
    protected abstract suspend fun selectPeriodosOcupados(
        imovelId: Long,
    ): List<PeriodoOcupadoProjection>

    @Transaction
    @Query("SELECT * FROM estadias WHERE id = :periodoIndisponivelId AND cliente_id IS NULL AND is_deleted = 0")
    protected abstract suspend fun selectPeriodoIndisponivel(
        periodoIndisponivelId: Long,
    ): PeriodoIndisponivelRegistrationProjection?
}
