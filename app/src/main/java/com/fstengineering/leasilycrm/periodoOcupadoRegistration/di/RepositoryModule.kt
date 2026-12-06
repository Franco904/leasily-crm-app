package com.fstengineering.leasilycrm.periodoOcupadoRegistration.di

import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ClienteQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.PeriodoOcupadoCommandRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.repositories.ClienteQueryRepositoryImpl
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.repositories.ImovelQueryRepositoryImpl
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.repositories.PeriodoOcupadoCommandRepositoryImpl
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.repositories.PeriodoOcupadoQueryRepositoryImpl
import org.koin.dsl.module

val periodoOcupadoRegistrationRepositoryModule = module {
    single { get<AppDatabase>().periodoOcupadoRegistrationClienteReadDataSource() }

    single<ImovelQueryRepository> {
        ImovelQueryRepositoryImpl(databaseDataSource = get())
    }

    single<PeriodoOcupadoQueryRepository> {
        PeriodoOcupadoQueryRepositoryImpl(databaseDataSource = get())
    }

    single<ClienteQueryRepository> {
        ClienteQueryRepositoryImpl(clienteReadDataSource = get())
    }

    single<PeriodoOcupadoCommandRepository> {
        PeriodoOcupadoCommandRepositoryImpl(
            databaseAdapter = get(),
            estadiaDatabaseDataSource = get(),
            estadiaFileDatabaseDataSource = get(),
            dateTimeProvider = get(),
        )
    }
}
