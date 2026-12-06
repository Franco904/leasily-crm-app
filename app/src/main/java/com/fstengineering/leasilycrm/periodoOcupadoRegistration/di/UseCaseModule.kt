package com.fstengineering.leasilycrm.periodoOcupadoRegistration.di

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadPeriodoIndisponivelUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadSelectableImoveisUseCase
import org.koin.dsl.module

val periodoOcupadoRegistrationUseCaseModule = module {
    factory {
        ReadEstadiaUseCase(periodoOcupadoRegistrationReadDataSource = get())
    }

    factory {
        ReadPeriodoIndisponivelUseCase(periodoOcupadoRegistrationReadDataSource = get())
    }

    factory {
        ReadSelectableImoveisUseCase(
            imovelReadDataSource = get(),
            periodoOcupadoRegistrationReadDataSource = get(),
        )
    }
}
