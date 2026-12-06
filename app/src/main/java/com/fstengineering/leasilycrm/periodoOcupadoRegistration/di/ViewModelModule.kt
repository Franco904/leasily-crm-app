package com.fstengineering.leasilycrm.periodoOcupadoRegistration.di

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.PeriodoOcupadoRegistrationViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val periodoOcupadoRegistrationViewModelModule = module {
    viewModel {
        PeriodoOcupadoRegistrationViewModel(
            route = get<SavedStateHandle>().toRoute(),
            readEstadia = get(),
            readSelectableImoveis = get(),
            periodoOcupadoRegistrationReadDataSource = get(),
            estadiaWriteDataSource = get(),
            periodoIndisponivelWriteDataSource = get(),
            imovelReadDataSource = get(),
            clienteReadDataSource = get(),
            sharedStorage = get(),
        )
    }
}
