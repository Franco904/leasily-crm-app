package com.fstengineering.leasilycrm.periodosOcupados.di

import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
import com.fstengineering.leasilycrm.periodosOcupados.presentation.PeriodosOcupadosViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val periodosOcupadosViewModelModule = module {
    viewModel {
        PeriodosOcupadosViewModel(
            registerEstadiaCheckOutUseCase = get(),
            undoRegisterEstadiaCheckOutUseCase = get(),
            estadiaSharedWriteDataSource = get(),
            plainLocalStorage = get(plainPreferencesQualifier),
            periodosOcupadosReadDataSource = get(),
            estadiaSharedReadDataSource = get(),
        )
    }
}
