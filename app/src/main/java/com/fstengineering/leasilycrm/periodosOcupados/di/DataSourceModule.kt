package com.fstengineering.leasilycrm.periodosOcupados.di

import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import org.koin.dsl.module

val periodosOcupadosDataSourceModule = module {
    single { get<AppDatabase>().periodosOcupadosReadDataSource() }
}
