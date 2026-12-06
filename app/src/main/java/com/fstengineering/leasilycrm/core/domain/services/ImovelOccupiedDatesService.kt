package com.fstengineering.leasilycrm.core.domain.services

import com.fstengineering.leasilycrm.core.domain.constants.PERIODO_INDISPONIVEL_INDEX
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppYearMonth
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelOccupiedDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelPeriodoOcupado
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap

object ImovelOccupiedDatesService {
    fun getPeriodosOcupadosGroupedByMonthYear(
        periodosOcupados: ImmutableList<ImovelPeriodoOcupado>
    ): ImmutableMap<AppYearMonth, ImmutableList<ImovelOccupiedDate>> {
        if (periodosOcupados.isEmpty()) return persistentMapOf()

        val occupiedDatesGrouped =
            mutableMapOf<AppYearMonth, PersistentList<ImovelOccupiedDate>>()

        var previousIndex: Int? = null
        var periodIndex = 0

        periodosOcupados.forEachIndexed { i, periodoOcupado ->
            val currentIndex =
                if (periodoOcupado.isPeriodoIndisponivel) PERIODO_INDISPONIVEL_INDEX else periodIndex

            val isLast = periodosOcupados.last() == periodoOcupado
            val next = periodosOcupados.getOrNull(i + 1)
            val isNextAdjacentToCurrentOne = periodoOcupado.checkOutDateTime.toDate() ==
                next?.checkInDateTime?.toDate()

            val nextIndex = when {
                isLast || !isNextAdjacentToCurrentOne -> null
                next.isPeriodoIndisponivel -> PERIODO_INDISPONIVEL_INDEX
                periodoOcupado.isPeriodoIndisponivel -> periodIndex
                else -> periodIndex + 1
            }

            val periodDatesGrouped = getPeriodOccupiedDatesGroupedByMonthAndYear(
                checkInDate = periodoOcupado.checkInDateTime.toDate(),
                checkOutDate = periodoOcupado.checkOutDateTime.toDate(),
                periodId = periodoOcupado.id,
                clienteId = periodoOcupado.clienteId,
                previousIndex = previousIndex,
                currentIndex = currentIndex,
                nextIndex = nextIndex,
            )

            periodDatesGrouped.entries.forEach { (monthYear, dates) ->
                val isMonthYearPresent =
                    occupiedDatesGrouped.keys.indexOf(monthYear) != -1

                if (isMonthYearPresent) {
                    occupiedDatesGrouped[monthYear] =
                        occupiedDatesGrouped[monthYear]
                            ?.addAll(dates) ?: persistentListOf()
                } else {
                    occupiedDatesGrouped[monthYear] = dates
                }
            }

            previousIndex = if (isNextAdjacentToCurrentOne) currentIndex else null
            if (!periodoOcupado.isPeriodoIndisponivel) periodIndex++
        }

        return occupiedDatesGrouped.toPersistentMap()
    }

    private fun getPeriodOccupiedDatesGroupedByMonthAndYear(
        checkInDate: AppDate,
        checkOutDate: AppDate,
        periodId: Long,
        clienteId: Long?,
        previousIndex: Int?,
        currentIndex: Int,
        nextIndex: Int?,
    ): ImmutableMap<AppYearMonth, PersistentList<ImovelOccupiedDate>> {
        var date = checkInDate

        val allOccupiedDates = mutableListOf<AppDate>()
        while (date <= checkOutDate) {
            allOccupiedDates.add(date)
            date = date.plusDays(1)
        }

        return allOccupiedDates
            .groupBy { date -> AppYearMonth.of(date.year, date.month) }
            .mapValues { (_, groupedDates) ->
                groupedDates
                    .toMutableList()
                    .map { occupiedDate ->
                        val isCheckInDate = occupiedDate == checkInDate
                        val isCheckOutDate = allOccupiedDates.size > 1
                            && occupiedDate == checkOutDate

                        ImovelOccupiedDate(
                            date = occupiedDate,
                            firstHalfPeriodIndex = if (isCheckInDate) previousIndex else currentIndex,
                            secondHalfPeriodIndex = if (isCheckOutDate) nextIndex else currentIndex,
                            periodId = periodId,
                            clienteId = clienteId,
                        )
                    }
                    .toPersistentList()
            }
            .toPersistentMap()
    }
}
