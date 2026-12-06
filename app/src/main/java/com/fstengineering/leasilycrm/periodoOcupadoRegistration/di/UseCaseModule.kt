package com.fstengineering.leasilycrm.periodoOcupadoRegistration.di

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadSelectableImoveisUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadUnavailablePeriodUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.WriteEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.WriteUnavailablePeriodUseCase
import org.koin.dsl.module

val periodoOcupadoRegistrationUseCaseModule = module {
    factory {
        ReadEstadiaUseCase(
            periodoOcupadoQueryRepository = get(),
            imovelQueryRepository = get(),
            clienteQueryRepository = get(),
        )
    }

    factory {
        ReadUnavailablePeriodUseCase(
            periodoOcupadoQueryRepository = get(),
            imovelQueryRepository = get(),
        )
    }

    factory {
        ReadSelectableImoveisUseCase(
            imovelQueryRepository = get(),
            periodoOcupadoQueryRepository = get(),
        )
    }

    factory {
        WriteEstadiaUseCase(periodoOcupadoCommandRepository = get())
    }

    factory {
        WriteUnavailablePeriodUseCase(periodoOcupadoCommandRepository = get())
    }
}
