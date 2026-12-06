package com.fstengineering.leasilycrm.periodoOcupadoRegistration.di

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadSelectableImoveisUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadUnavailablePeriodUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.WriteUnavailablePeriodUseCase
import org.koin.dsl.module

val periodoOcupadoRegistrationUseCaseModule = module {
    factory {
        ReadEstadiaUseCase(periodoOcupadoRegistrationReadDataSource = get())
    }

    factory {
        ReadUnavailablePeriodUseCase(
            periodoOcupadoRegistrationReadDataSource = get(),
            imovelReadDataSource = get(),
        )
    }

    factory {
        ReadSelectableImoveisUseCase(
            imovelReadDataSource = get(),
            periodoOcupadoRegistrationReadDataSource = get(),
        )
    }

    factory {
        WriteUnavailablePeriodUseCase(unavailablePeriodWriteDataSource = get())
    }
}
