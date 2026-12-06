package com.fstengineering.leasilycrm.core.infra.dataSources.database

import androidx.room.Dao
import androidx.room.Query
import com.fstengineering.leasilycrm.core.application.models.EstadiaCheckInCheckOutCountsReadModel
import com.fstengineering.leasilycrm.core.application.models.PeriodoOcupadoNotificationReadModel
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCheckInCheckOutCountsProjection
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoNotificationProjection
import com.fstengineering.leasilycrm.core.infra.mappers.toReadModel
import com.fstengineering.leasilycrm.core.infra.utils.asDatabaseFlowResult
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Leitura de Estadia usada por mais de um contexto delimitado: pela notificação de check-in e
 * check-out e pelos contadores do Home e da listagem de Períodos Ocupados.
 */
@Dao
abstract class EstadiaSharedReadDataSource : KoinComponent {
    private val dateTimeProvider: AppDateTimeProvider by inject()

    /**
     * Lista as Estadias "Aguardando check-in" ou "Em andamento" com check-in ou check-out no dia
     * de hoje, que tenham Cliente, Imóvel e Proprietário.
     */
    suspend fun getCheckInsAndCheckOutsOfToday(): AppResult<List<PeriodoOcupadoNotificationReadModel>> =
        onDatabase {
            selectCheckInsAndCheckOutsOfToday(dateTimeProvider.now().toEpochMillisUTC())
                .map { it.toReadModel() }
        }

    /**
     * Observa quantas Estadias já passaram do check-in e quantas do check-out sem o registro
     * correspondente, até o fim do dia de hoje.
     */
    fun watchCheckInCheckOutPendentesCounts(): Flow<AppResult<EstadiaCheckInCheckOutCountsReadModel>> =
        observeCheckInCheckOutPendentesCounts(dateTimeProvider.now().withHourMinute(23, 59))
            .map {
                EstadiaCheckInCheckOutCountsReadModel(
                    estadiasAbleToCheckInCount = it.estadiasAbleToCheckInCount,
                    estadiasAbleToCheckOutCount = it.estadiasAbleToCheckOutCount,
                )
            }
            .asDatabaseFlowResult()

    @Query(
        """
        SELECT
            t.name AS tenant_name,
            p.property_type_id AS property_type_id,
            po.name AS property_owner_name,
            s.check_in_date_time,
            s.check_out_date_time,
            s.status,

            CASE 
                WHEN date(s.check_in_date_time / 1000, 'unixepoch') = date(:nowTimestamp / 1000, 'unixepoch', 'localtime')
                THEN 1 ELSE 0
            END AS is_check_in_today,

            CASE 
                WHEN date(s.check_out_date_time / 1000, 'unixepoch') = date(:nowTimestamp / 1000, 'unixepoch', 'localtime')
                THEN 1 ELSE 0
            END AS is_check_out_today

        FROM stays s
        LEFT JOIN lead_tenants_read_view t ON s.tenant_id = t.id AND t.is_deleted = 0
        LEFT JOIN properties p ON s.property_id = p.id AND p.is_deleted = 0
        LEFT JOIN property_owners po ON p.property_owner_id = po.id AND po.is_deleted = 0
        WHERE (s.status = 0 OR s.status = 1)
        AND s.tenant_id IS NOT NULL
        AND t.name IS NOT NULL
        AND p.property_type_id IS NOT NULL
        AND po.name IS NOT NULL
        AND (
            date(s.check_in_date_time / 1000, 'unixepoch', 'localtime') = date(:nowTimestamp / 1000, 'unixepoch', 'localtime')
            OR date(s.check_out_date_time / 1000, 'unixepoch', 'localtime') = date(:nowTimestamp / 1000, 'unixepoch', 'localtime')
        )
        AND s.is_deleted = 0
        """
    )
    protected abstract suspend fun selectCheckInsAndCheckOutsOfToday(
        nowTimestamp: Long,
    ): List<PeriodoOcupadoNotificationProjection>

    @Query(
        """
        SELECT
        COUNT(
            CASE 
                WHEN s.status = 0 AND :nowStartOfDay >= s.check_in_date_time 
                THEN 1
            END
        ) AS stays_able_to_check_in_count,
        COUNT(
            CASE 
                WHEN s.status < 2 AND :nowStartOfDay >= s.check_out_date_time 
                THEN 1
            END
        ) AS stays_able_to_check_out_count
        FROM stays s
        WHERE is_deleted = 0
        """
    )
    protected abstract fun observeCheckInCheckOutPendentesCounts(
        nowStartOfDay: AppDateTime,
    ): Flow<EstadiaCheckInCheckOutCountsProjection>
}
