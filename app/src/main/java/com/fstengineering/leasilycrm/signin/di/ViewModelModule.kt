package com.fstengineering.leasilycrm.signin.di

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.fstengineering.leasilycrm.signin.presentation.SignInViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val signinViewModelModule = module {
    viewModel {
        SignInViewModel(
            route = get<SavedStateHandle>().toRoute(),
            signIn = get(),
            credentialManager = get(),
        )
    }
}
