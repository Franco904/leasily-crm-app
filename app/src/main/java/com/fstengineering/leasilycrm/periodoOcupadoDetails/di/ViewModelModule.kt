package com.fstengineering.leasilycrm.periodoOcupadoDetails.di

import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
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
            estadiaSharedWriteDataSource = get(),
            plainLocalStorage = get(plainPreferencesQualifier),
            periodoOcupadoQueryRepository = get<PeriodoOcupadoQueryRepository>(),
        )
    }
}
