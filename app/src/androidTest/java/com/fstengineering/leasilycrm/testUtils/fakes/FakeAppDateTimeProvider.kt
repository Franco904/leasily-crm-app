package com.fstengineering.leasilycrm.testUtils.fakes

import com.fstengineering.leasilycrm.core.domain.providers.SystemAppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime

/** Relógio controlado pelo teste: `now()` devolve [currentDateTime]. */
class FakeAppDateTimeProvider(
    var currentDateTime: AppDateTime = SystemAppDateTimeProvider().now(),
) : AppDateTimeProvider {
    override fun now(): AppDateTime = currentDateTime
}
