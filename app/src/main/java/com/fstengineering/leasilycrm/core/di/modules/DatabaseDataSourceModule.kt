package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.infra.adapters.DatabaseAdapter
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaDatabaseDataSourceImpl
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaFileDatabaseDataSourceImpl
import com.fstengineering.leasilycrm.core.infra.dataSources.database.ImovelDatabaseDataSourceImpl
import com.fstengineering.leasilycrm.core.infra.dataSources.database.MovimentacaoFinanceiraDatabaseDataSourceImpl
import com.fstengineering.leasilycrm.core.infra.dataSources.database.UserAnalyticsDatabaseDataSourceImpl
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaFileDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.ImovelDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.MovimentacaoFinanceiraDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.UserAnalyticsDatabaseDataSource
import org.koin.dsl.module

val databaseDataSourceModule = module {
    single { get<AppDatabase>().imovelSharedWriteDataSource() }
    single { get<AppDatabase>().clienteSharedReadDataSource() }
    single { get<AppDatabase>().atendimentoSharedWriteDataSource() }

    single { DatabaseAdapter(db = get()) }

    single<UserAnalyticsDatabaseDataSource> {
        UserAnalyticsDatabaseDataSourceImpl(dao = get())
    }

    single<ImovelDatabaseDataSource> {
        ImovelDatabaseDataSourceImpl(dao = get())
    }

    single<EstadiaDatabaseDataSource> {
        EstadiaDatabaseDataSourceImpl(dao = get(), dateTimeProvider = get<AppDateTimeProvider>())
    }

    single<EstadiaFileDatabaseDataSource> {
        EstadiaFileDatabaseDataSourceImpl(dao = get())
    }

    single<MovimentacaoFinanceiraDatabaseDataSource> {
        MovimentacaoFinanceiraDatabaseDataSourceImpl(dao = get())
    }
}
