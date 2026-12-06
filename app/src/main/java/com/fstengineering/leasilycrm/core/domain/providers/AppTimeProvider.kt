package com.fstengineering.leasilycrm.core.domain.providers

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppTime
import java.time.LocalTime

class AppTimeProvider {
    fun now(): AppTime {
        val now = LocalTime.now()

        return AppTime { now }
    }
}
