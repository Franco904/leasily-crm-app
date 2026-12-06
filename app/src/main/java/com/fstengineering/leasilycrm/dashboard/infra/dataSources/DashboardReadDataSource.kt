package com.fstengineering.leasilycrm.dashboard.infra.dataSources

import androidx.room.Dao
import androidx.room.Query
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.core.infra.utils.asDatabaseFlowResult
import com.fstengineering.leasilycrm.dashboard.infra.mappers.toReadModel
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthAmountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthClienteTagAmountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthClienteTagCountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthCountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthNeighborhoodAmountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthNeighborhoodCountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.OrigemContatoCountProjection
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Leitura dos KPIs do Corretor. As séries mensais cobrem os últimos 12 meses e trazem só os meses
 * com dado: quem exibe preenche os meses sem dado.
 */
@Dao
abstract class DashboardReadDataSource {
    /** Observa os Leads gerados por mês, sem os Clientes excluídos. */
    fun watchGeneratedLeadsPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, Int>>> =
        observeGeneratedLeadsPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa os Leads gerados por mês e por tag do Cliente; o Cliente sem tag fica de fora. */
    fun watchGeneratedLeadsPerClienteTagPerMonth():
        Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>> =
        observeGeneratedLeadsPerClienteTagPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /**
     * Observa a distribuição das Origens do contato entre os Leads, em percentual arredondado.
     * Conta todos os Leads atuais, sem recorte de período.
     */
    fun watchOrigemContatoDistribution(): Flow<AppResult<ImmutableMap<String?, Double>>> =
        observeLeadsPerOrigemContato()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa as novas reservas de Estadia por mês; o Período indisponível não conta. */
    fun watchNewEstadiaBookingsPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, Int>>> =
        observeNewEstadiaBookingsPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa as novas reservas de Estadia por mês e por tag do Cliente. */
    fun watchNewEstadiaBookingsPerClienteTagPerMonth():
        Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>> =
        observeNewEstadiaBookingsPerClienteTagPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa as novas reservas de Estadia por mês nos 3 Bairros com mais reservas do mês. */
    fun watchNewEstadiaBookingsPerTop3NeighborhoodsPerMonth():
        Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>> =
        observeNewEstadiaBookingsPerNeighborhoodPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa o Faturamento por mês, só com as Estadias que têm Comissão. */
    fun watchFaturamentoPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, AppDecimal>>> =
        observeFaturamentoPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa o Faturamento por mês e por tag do Cliente. */
    fun watchFaturamentoPerClienteTagPerMonth():
        Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>> =
        observeFaturamentoPerClienteTagPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa o Faturamento por mês nos 3 Bairros com mais Faturamento do mês. */
    fun watchFaturamentoPerTop3NeighborhoodsPerMonth():
        Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>> =
        observeFaturamentoPerNeighborhoodPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    /** Observa o Ticket médio por mês, só com as Estadias que têm Comissão. */
    fun watchTicketMedioPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, AppDecimal>>> =
        observeTicketMedioPerMonth()
            .map { it.toReadModel() }
            .asDatabaseFlowResult()

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(create_date_time / 1000, 'unixepoch')) AS month_year,
            COUNT(*) AS total
        FROM lead_tenants
        WHERE is_deleted = 0
            AND datetime(create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
        GROUP BY month_year
        """
    )
    protected abstract fun observeGeneratedLeadsPerMonth(): Flow<List<MonthCountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(t.create_date_time / 1000, 'unixepoch')) AS month_year,
            t.tag AS cliente_tag,
            COUNT(*) AS total
        FROM lead_tenants_read_view t
        WHERE t.is_deleted = 0
            AND datetime(t.create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
            AND t.tag IS NOT NULL
        GROUP BY month_year, t.tag
        """
    )
    protected abstract fun observeGeneratedLeadsPerClienteTagPerMonth():
        Flow<List<MonthClienteTagCountProjection>>

    @Query(
        """
        SELECT
            t.contact_origin AS origem_contato,
            COUNT(*) AS lead_count
        FROM lead_tenants_read_view t
        WHERE status = 0
            AND is_deleted = 0
        GROUP BY t.contact_origin
        """
    )
    protected abstract fun observeLeadsPerOrigemContato(): Flow<List<OrigemContatoCountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(create_date_time / 1000, 'unixepoch')) AS month_year,
            COUNT(*) AS total
        FROM stays
        WHERE is_deleted = 0
            AND tenant_id IS NOT NULL
            AND datetime(create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
        GROUP BY month_year
        """
    )
    protected abstract fun observeNewEstadiaBookingsPerMonth(): Flow<List<MonthCountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(s.create_date_time / 1000, 'unixepoch')) AS month_year,
            t.tag AS cliente_tag,
            COUNT(*) AS total
        FROM stays s
        INNER JOIN lead_tenants t
            ON s.tenant_id = t.id
            AND t.is_deleted = 0
        WHERE s.is_deleted = 0
            AND datetime(s.create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
            AND t.tag IS NOT NULL
        GROUP BY month_year, t.tag
        """
    )
    protected abstract fun observeNewEstadiaBookingsPerClienteTagPerMonth():
        Flow<List<MonthClienteTagCountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(s.create_date_time / 1000, 'unixepoch')) AS month_year,
            p.neighborhood AS neighborhood,
            COUNT(*) AS total
        FROM stays s
        INNER JOIN properties p
            ON s.property_id = p.id
            AND p.is_deleted = 0
        WHERE s.is_deleted = 0
            AND s.tenant_id IS NOT NULL
            AND datetime(s.create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
        GROUP BY month_year, p.neighborhood
        ORDER BY total DESC
        """
    )
    protected abstract fun observeNewEstadiaBookingsPerNeighborhoodPerMonth():
        Flow<List<MonthNeighborhoodCountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(create_date_time / 1000, 'unixepoch')) AS month_year,
            SUM(commission) AS amount
        FROM stays
        WHERE is_deleted = 0
            AND tenant_id IS NOT NULL
            AND datetime(create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
            AND commission IS NOT NULL
        GROUP BY month_year
        """
    )
    protected abstract fun observeFaturamentoPerMonth(): Flow<List<MonthAmountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(s.create_date_time / 1000, 'unixepoch')) AS month_year,
            t.tag AS cliente_tag,
            SUM(commission) AS amount
        FROM stays s
        INNER JOIN lead_tenants t
            ON s.tenant_id = t.id
            AND t.is_deleted = 0
        WHERE s.is_deleted = 0
            AND datetime(s.create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
            AND commission IS NOT NULL
            AND t.tag IS NOT NULL
        GROUP BY month_year, t.tag
        """
    )
    protected abstract fun observeFaturamentoPerClienteTagPerMonth():
        Flow<List<MonthClienteTagAmountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(s.create_date_time / 1000, 'unixepoch')) AS month_year,
            p.neighborhood AS neighborhood,
            SUM(commission) AS amount
        FROM stays s
        INNER JOIN properties p
            ON s.property_id = p.id
            AND p.is_deleted = 0
        WHERE s.is_deleted = 0
            AND s.tenant_id IS NOT NULL
            AND datetime(s.create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
            AND commission IS NOT NULL
        GROUP BY month_year, p.neighborhood
        ORDER BY amount DESC
        """
    )
    protected abstract fun observeFaturamentoPerNeighborhoodPerMonth():
        Flow<List<MonthNeighborhoodAmountProjection>>

    @Query(
        """
        SELECT
            strftime('%m-%Y', datetime(create_date_time / 1000, 'unixepoch')) AS month_year,
            ROUND(SUM(commission) * 1.0 / COUNT(*), 2) AS amount
        FROM stays
        WHERE is_deleted = 0
            AND tenant_id IS NOT NULL
            AND datetime(create_date_time / 1000, 'unixepoch') >= datetime('now', '-12 months')
            AND commission IS NOT NULL
        GROUP BY month_year
        """
    )
    protected abstract fun observeTicketMedioPerMonth(): Flow<List<MonthAmountProjection>>
}
