package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.infra.adapters.DatabaseAdapter
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.core.infra.dataSources.database.UserAnalyticsDatabaseDataSourceImpl
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.UserAnalyticsDatabaseDataSource
import org.koin.dsl.module

val databaseDataSourceModule = module {
    single { get<AppDatabase>().imovelSharedWriteDataSource() }
    single { get<AppDatabase>().clienteSharedReadDataSource() }
    single { get<AppDatabase>().atendimentoSharedWriteDataSource() }

    single { get<AppDatabase>().estadiaSharedWriteDataSource() }
    single { get<AppDatabase>().estadiaSharedReadDataSource() }

    single { DatabaseAdapter(db = get()) }

    single<UserAnalyticsDatabaseDataSource> {
        UserAnalyticsDatabaseDataSourceImpl(dao = get())
    }
}
