package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.EstadiaDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.EstadiaFileDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.ImovelDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.MovimentacaoFinanceiraDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.UserAnalyticsDao
import org.koin.dsl.module

val daoModule = module {
    single<AppDatabase> { AppDatabase.buildDatabase(appContext = get()) }

    single<UserAnalyticsDao> { get<AppDatabase>().userAnalyticsDao() }
    single<ImovelDao> { get<AppDatabase>().imovelDao() }

    single<EstadiaDao> { get<AppDatabase>().estadiaDao() }
    single<EstadiaFileDao> { get<AppDatabase>().estadiaFileDao() }
    single<MovimentacaoFinanceiraDao> { get<AppDatabase>().movimentacaoFinanceiraDao() }
}
