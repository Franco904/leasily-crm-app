package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.application.stores.CorretorSessionSharedStore
import com.fstengineering.leasilycrm.core.application.stores.SettingsSharedStore
import com.fstengineering.leasilycrm.core.di.qualifiers.encryptedPreferencesQualifier
import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
import com.fstengineering.leasilycrm.core.domain.providers.AppDateProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.AppDateTimeProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.AppTimeProviderImpl
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppTimeProvider
import com.fstengineering.leasilycrm.core.infra.stores.CorretorSessionSharedStoreImpl
import com.fstengineering.leasilycrm.core.infra.stores.SettingsSharedStoreImpl
import org.koin.dsl.module

val repositoryModule = module {
    single<SettingsSharedStore> {
        SettingsSharedStoreImpl(
            plainLocalStorage = get(plainPreferencesQualifier),
        )
    }

    single<CorretorSessionSharedStore> {
        CorretorSessionSharedStoreImpl(
            encryptedLocalStorage = get(encryptedPreferencesQualifier),
        )
    }

    single<AppDateProvider> { AppDateProviderImpl() }
    single<AppDateTimeProvider> { AppDateTimeProviderImpl() }
    single<AppTimeProvider> { AppTimeProviderImpl() }
}
