package com.fstengineering.leasilycrm.occupiedPeriods.di

import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
import com.fstengineering.leasilycrm.occupiedPeriods.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.occupiedPeriods.infra.repositories.PeriodoOcupadoQueryRepositoryImpl
import org.koin.dsl.module

val occupiedPeriodsRepositoryModule = module {
    single<PeriodoOcupadoQueryRepository> {
        PeriodoOcupadoQueryRepositoryImpl(
            periodoOcupadoDatabaseDataSource = get(),
            plainLocalStorage = get(plainPreferencesQualifier),
        )
    }
}
