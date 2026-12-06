package com.fstengineering.leasilycrm.home.di

import com.fstengineering.leasilycrm.core.di.qualifiers.encryptedPreferencesQualifier
import com.fstengineering.leasilycrm.home.application.repositories.CorretorQueryRepository
import com.fstengineering.leasilycrm.home.infra.repositories.CorretorQueryRepositoryImpl
import org.koin.dsl.module

val homeRepositoryModule = module {
    single<CorretorQueryRepository> {
        CorretorQueryRepositoryImpl(
            encryptedLocalStorage = get(encryptedPreferencesQualifier),
        )
    }
}
