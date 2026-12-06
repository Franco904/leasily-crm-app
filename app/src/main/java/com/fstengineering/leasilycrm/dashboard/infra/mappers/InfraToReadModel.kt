package com.fstengineering.leasilycrm.dashboard.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthAmountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthClienteTagAmountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthClienteTagCountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthCountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthNeighborhoodAmountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.MonthNeighborhoodCountProjection
import com.fstengineering.leasilycrm.dashboard.infra.projections.OrigemContatoCountProjection
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toPersistentMap
import kotlin.math.roundToInt

private const val TOP_NEIGHBORHOODS_COUNT = 3

@JvmName("monthCountToReadModel")
fun List<MonthCountProjection>.toReadModel(): ImmutableMap<CalendarMonthYear, Int> =
    associate { it.monthYear.toCalendarMonthYear() to it.total }.toPersistentMap()

@JvmName("monthClienteTagCountToReadModel")
fun List<MonthClienteTagCountProjection>.toReadModel():
    ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>> =
    groupBy { it.monthYear.toCalendarMonthYear() }
        .mapValues { (_, projections) ->
            projections.associate { it.clienteTag to it.total }.toPersistentMap()
        }
        .toPersistentMap()

/** Mantém os 3 primeiros Bairros de cada mês, na ordem em que a consulta os devolve. */
@JvmName("monthNeighborhoodCountToReadModel")
fun List<MonthNeighborhoodCountProjection>.toReadModel():
    ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>> =
    groupBy { it.monthYear.toCalendarMonthYear() }
        .mapValues { (_, projections) ->
            projections
                .take(TOP_NEIGHBORHOODS_COUNT)
                .associate { it.neighborhood to it.total }
                .toPersistentMap()
        }
        .toPersistentMap()

@JvmName("monthAmountToReadModel")
fun List<MonthAmountProjection>.toReadModel(): ImmutableMap<CalendarMonthYear, AppDecimal> =
    associate { it.monthYear.toCalendarMonthYear() to it.amount }.toPersistentMap()

@JvmName("monthClienteTagAmountToReadModel")
fun List<MonthClienteTagAmountProjection>.toReadModel():
    ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>> =
    groupBy { it.monthYear.toCalendarMonthYear() }
        .mapValues { (_, projections) ->
            projections.associate { it.clienteTag to it.amount }.toPersistentMap()
        }
        .toPersistentMap()

/** Mantém os 3 primeiros Bairros de cada mês, na ordem em que a consulta os devolve. */
@JvmName("monthNeighborhoodAmountToReadModel")
fun List<MonthNeighborhoodAmountProjection>.toReadModel():
    ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>> =
    groupBy { it.monthYear.toCalendarMonthYear() }
        .mapValues { (_, projections) ->
            projections
                .take(TOP_NEIGHBORHOODS_COUNT)
                .associate { it.neighborhood to it.amount }
                .toPersistentMap()
        }
        .toPersistentMap()

/** Percentual de Leads por Origem do contato, arredondado; a Origem sem Lead não aparece. */
@JvmName("origemContatoCountToReadModel")
fun List<OrigemContatoCountProjection>.toReadModel(): ImmutableMap<String?, Double> {
    val totalLeads = sumOf { it.leadCount }

    return sortedBy { it.origemContato }
        .associate {
            val percent = (it.leadCount.toDouble() / totalLeads) * 100

            it.origemContato to percent.roundToInt().toDouble()
        }
        .filterValues { it > 0.0 }
        .toPersistentMap()
}

private fun String.toCalendarMonthYear(): CalendarMonthYear {
    val (month, year) = split("-")

    return CalendarMonthYear(month = month.toInt(), year = year.toInt())
}
