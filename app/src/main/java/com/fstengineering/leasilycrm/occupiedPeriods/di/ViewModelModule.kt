package com.fstengineering.leasilycrm.occupiedPeriods.di

import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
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
            occupiedPeriodsReadDataSource = get(),
            estadiaSharedReadDataSource = get(),
        )
    }
}
