package com.fstengineering.leasilycrm.core.domain.providers

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import java.time.LocalDate

class AppDateProvider {
    fun now(): AppDate = AppDate(date = LocalDate.now())
}
