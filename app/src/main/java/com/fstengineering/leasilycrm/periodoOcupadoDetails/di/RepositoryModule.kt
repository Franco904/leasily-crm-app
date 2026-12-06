package com.fstengineering.leasilycrm.periodoOcupadoDetails.di

import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.ClienteQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.repositories.ClienteQueryRepositoryImpl
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.repositories.ImovelQueryRepositoryImpl
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.repositories.PeriodoOcupadoQueryRepositoryImpl
import org.koin.dsl.module

val periodoOcupadoDetailsRepositoryModule = module {
    single { get<AppDatabase>().periodoOcupadoDetailsClienteReadDataSource() }

    single<PeriodoOcupadoQueryRepository> {
        PeriodoOcupadoQueryRepositoryImpl(
            estadiaDatabaseDataSource = get(),
            plainLocalStorage = get(plainPreferencesQualifier),
        )
    }

    single<ImovelQueryRepository> {
        ImovelQueryRepositoryImpl(
            imovelDatabaseDataSource = get(),
        )
    }

    single<ClienteQueryRepository> {
        ClienteQueryRepositoryImpl(
            clienteReadDataSource = get(),
        )
    }
}
