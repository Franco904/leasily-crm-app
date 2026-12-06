package com.fstengineering.leasilycrm.profile.di

import com.fstengineering.leasilycrm.core.di.qualifiers.encryptedPreferencesQualifier
import com.fstengineering.leasilycrm.profile.application.repositories.CorretorCommandRepository
import com.fstengineering.leasilycrm.profile.application.repositories.CorretorQueryRepository
import com.fstengineering.leasilycrm.profile.infra.repositories.CorretorCommandRepositoryImpl
import com.fstengineering.leasilycrm.profile.infra.repositories.CorretorQueryRepositoryImpl
import org.koin.dsl.module

val profileRepositoryModule = module {
    single<CorretorCommandRepository> {
        CorretorCommandRepositoryImpl(
            remoteDataSource = get(),
            encryptedLocalStorage = get(encryptedPreferencesQualifier),
        )
    }

    single<CorretorQueryRepository> {
        CorretorQueryRepositoryImpl(
            encryptedLocalStorage = get(encryptedPreferencesQualifier),
        )
    }
}
