package com.fstengineering.leasilycrm.periodoOcupadoDetails.di

import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.PeriodoOcupadoDetailsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val periodoOcupadoDetailsViewModelModule = module {
    viewModel {
        PeriodoOcupadoDetailsViewModel(
            watchPeriodoOcupado = get(),
            registerEstadiaCheckOut = get(),
            undoRegisterEstadiaCheckOut = get(),
            periodoOcupadoSharedCommandRepository = get(),
            periodoOcupadoQueryRepository = get<PeriodoOcupadoQueryRepository>(),
        )
    }
}
