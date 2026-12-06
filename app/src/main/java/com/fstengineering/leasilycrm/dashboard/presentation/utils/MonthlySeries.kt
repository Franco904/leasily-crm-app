package com.fstengineering.leasilycrm.dashboard.presentation.utils

import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toPersistentMap

/** Devolve a série com todos os [months], com [missing] nos meses sem dado. */
fun <V> ImmutableMap<CalendarMonthYear, V>.withMonths(
    months: ImmutableList<CalendarMonthYear>,
    missing: V,
): ImmutableMap<CalendarMonthYear, V> =
    months.associateWith { this[it] ?: missing }.toPersistentMap()
