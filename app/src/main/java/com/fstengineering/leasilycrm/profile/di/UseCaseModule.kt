package com.fstengineering.leasilycrm.profile.di

import com.fstengineering.leasilycrm.profile.application.useCases.WriteCorretorUseCase
import org.koin.dsl.module

val profileUseCaseModule = module {
    factory {
        WriteCorretorUseCase(corretorLocalStorage = get(), corretorApi = get())
    }
}
