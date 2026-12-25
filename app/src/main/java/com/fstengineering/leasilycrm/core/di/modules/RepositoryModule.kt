package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.domain.providers.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.providers.AppTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.SystemAppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import org.koin.dsl.module

val repositoryModule = module {
    single { AppDateProvider() }
    single<AppDateTimeProvider> { SystemAppDateTimeProvider() }
    single { AppTimeProvider() }
}
