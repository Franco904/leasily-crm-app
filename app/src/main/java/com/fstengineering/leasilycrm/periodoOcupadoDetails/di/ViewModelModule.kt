package com.fstengineering.leasilycrm.periodoOcupadoDetails.di

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.fstengineering.leasilycrm.core.di.qualifiers.plainPreferencesQualifier
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.PeriodoOcupadoDetailsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val periodoOcupadoDetailsViewModelModule = module {
    viewModel {
        PeriodoOcupadoDetailsViewModel(
            route = get<SavedStateHandle>().toRoute(),
            periodoOcupadoDetailsReadDataSource = get(),
            registerEstadiaCheckOut = get(),
            undoRegisterEstadiaCheckOut = get(),
            estadiaSharedWriteDataSource = get(),
            plainLocalStorage = get(plainPreferencesQualifier),
        )
    }
}
