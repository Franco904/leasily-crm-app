package com.fstengineering.leasilycrm.occupiedPeriods.di

import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import org.koin.dsl.module

val occupiedPeriodsDataSourceModule = module {
    single { get<AppDatabase>().occupiedPeriodsReadDataSource() }
}
