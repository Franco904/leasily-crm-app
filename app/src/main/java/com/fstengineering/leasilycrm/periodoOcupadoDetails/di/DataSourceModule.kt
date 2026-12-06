package com.fstengineering.leasilycrm.periodoOcupadoDetails.di

import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import org.koin.dsl.module

val periodoOcupadoDetailsDataSourceModule = module {
    single { get<AppDatabase>().periodoOcupadoDetailsReadDataSource() }
}
