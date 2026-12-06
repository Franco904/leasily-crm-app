package com.fstengineering.leasilycrm.dashboard.di

import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import org.koin.dsl.module

val dashboardDataSourceModule = module {
    single { get<AppDatabase>().dashboardReadDataSource() }
}
