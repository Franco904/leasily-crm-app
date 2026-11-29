package com.fstengineering.leasilycrm.core.presentation.utils

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate

fun getMonthTimestamp(month: Int, year: Int): Long {
    return AppDate.of(year, month, dayOfMonth = 1).toEpochMillisUTC()
}

fun getNumberOfDaysOfMonth(month: Int, year: Int): Int {
    return AppDate.of(year, month, dayOfMonth = 1).date.lengthOfMonth()
}

/** Posição do dia 1 na semana que começa no domingo: de 1 (domingo) a 7 (sábado). */
fun getFirstDayOfWeekOfMonth(month: Int, year: Int): Int {
    val isoDayOfWeek = AppDate.of(year, month, dayOfMonth = 1).date.dayOfWeek.value

    return isoDayOfWeek % 7 + 1
}
