package com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.services

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.valueObjects.PeriodoOcupadoInterval
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet

object ImovelOccupiedDatesService {
    fun getOccupiedDates(
        periodosOcupados: ImmutableList<PeriodoOcupadoInterval>,
        periodoOcupadoToEditId: Long?,
    ): ImmutableSet<AppDate> {
        if (periodosOcupados.isEmpty()) return persistentSetOf()

        val relevantPeriods = periodosOcupados
            .sortedBy { it.checkInDateTime }
            .filter { (estadiaId, _, _) -> periodoOcupadoToEditId == null || estadiaId != periodoOcupadoToEditId }

        return relevantPeriods
            .flatMap { (_, imovelCheckInDateTime, imovelCheckOutDateTime) ->
                val isCheckInAlsoACheckOut =
                    relevantPeriods.any { (_, _, otherCheckOutDateTime) ->
                        imovelCheckInDateTime.toDate() == otherCheckOutDateTime.toDate()
                    }

                val isCheckOutAlsoACheckIn =
                    relevantPeriods.any { (_, otherCheckInDateTime, _) ->
                        imovelCheckOutDateTime.toDate() == otherCheckInDateTime.toDate()
                    }

                val startDateTime =
                    if (isCheckInAlsoACheckOut) imovelCheckInDateTime
                    else imovelCheckInDateTime.plusDays(1)

                val endDateTime =
                    if (isCheckOutAlsoACheckIn) imovelCheckOutDateTime
                    else imovelCheckOutDateTime.minusDays(1)

                generateSequence(startDateTime) { it.plusDays(1) }
                    .takeWhile { it <= endDateTime }
                    .map { it.toDate() }
            }
            .toPersistentSet()
    }
}
