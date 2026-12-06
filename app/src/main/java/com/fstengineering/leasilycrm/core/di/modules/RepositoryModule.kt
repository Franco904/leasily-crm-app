package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.domain.providers.AppDateProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.AppDateTimeProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.AppTimeProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppTimeProvider
import com.fstengineering.leasilycrm.core.infra.repositories.CorretorSyncRepository
import org.koin.dsl.module

val repositoryModule = module {
    single { CorretorSyncRepository(corretorApi = get(), corretorLocalStorage = get()) }

    single<AppDateProvider> { AppDateProviderImpl() }
    single<AppDateTimeProvider> { AppDateTimeProviderImpl() }
    single<AppTimeProvider> { AppTimeProviderImpl() }
}
