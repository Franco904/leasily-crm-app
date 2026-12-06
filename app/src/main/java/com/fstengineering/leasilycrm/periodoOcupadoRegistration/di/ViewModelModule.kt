package com.fstengineering.leasilycrm.periodoOcupadoRegistration.di

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.PeriodoOcupadoRegistrationViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val periodoOcupadoRegistrationViewModelModule = module {
    viewModel {
        PeriodoOcupadoRegistrationViewModel(
            readEstadia = get(),
            readUnavailablePeriod = get(),
            readSelectableImoveis = get(),
            estadiaWriteDataSource = get(),
            writeUnavailablePeriod = get(),
            imovelQueryRepository = get(),
            clienteQueryRepository = get(),
            sharedStorage = get(),
        )
    }
}
