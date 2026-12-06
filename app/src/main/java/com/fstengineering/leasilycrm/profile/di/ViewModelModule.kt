package com.fstengineering.leasilycrm.profile.di

import com.fstengineering.leasilycrm.profile.presentation.ProfileViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val profileViewModelModule = module {
    viewModel {
        ProfileViewModel(
            writeCorretor = get(),
            credentialManager = get(),
            corretorSessionService = get(),
            corretorQueryRepository = get(),
        )
    }
}
