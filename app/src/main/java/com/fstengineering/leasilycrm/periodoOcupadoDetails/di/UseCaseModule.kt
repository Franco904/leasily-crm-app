package com.fstengineering.leasilycrm.periodoOcupadoDetails.di

import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.useCases.WatchPeriodoOcupadoUseCase
import org.koin.dsl.module

val periodoOcupadoDetailsUseCaseModule = module {
    factory {
        WatchPeriodoOcupadoUseCase(
            periodoOcupadoQueryRepository = get(),
            imovelQueryRepository = get(),
            clienteQueryRepository = get(),
        )
    }
}
