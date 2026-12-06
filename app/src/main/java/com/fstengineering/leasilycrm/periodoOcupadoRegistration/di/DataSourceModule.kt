package com.fstengineering.leasilycrm.periodoOcupadoRegistration.di

import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import org.koin.dsl.module

val periodoOcupadoRegistrationDataSourceModule = module {
    single { get<AppDatabase>().estadiaWriteDataSource() }
    single { get<AppDatabase>().periodoIndisponivelWriteDataSource() }
    single { get<AppDatabase>().periodoOcupadoRegistrationReadDataSource() }

    single { get<AppDatabase>().periodoOcupadoRegistrationImovelReadDataSource() }
    single { get<AppDatabase>().periodoOcupadoRegistrationClienteReadDataSource() }
}
