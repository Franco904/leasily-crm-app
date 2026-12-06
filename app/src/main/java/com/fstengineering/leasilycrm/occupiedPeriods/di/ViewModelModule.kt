package com.fstengineering.leasilycrm.occupiedPeriods.di

import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
import com.fstengineering.leasilycrm.occupiedPeriods.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.occupiedPeriods.presentation.OccupiedPeriodsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val occupiedPeriodsViewModelModule = module {
    viewModel {
        OccupiedPeriodsViewModel(
            registerEstadiaCheckOutUseCase = get(),
            undoRegisterEstadiaCheckOutUseCase = get(),
            estadiaSharedWriteDataSource = get(),
            plainLocalStorage = get(plainPreferencesQualifier),
            periodoOcupadoQueryRepository = get<PeriodoOcupadoQueryRepository>(),
            estadiaSharedReadDataSource = get(),
        )
    }
}
