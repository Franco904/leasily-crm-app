package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.application.useCases.RegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.application.useCases.UndoRegisterEstadiaCheckOutUseCase
import org.koin.dsl.module

val useCaseModule = module {
    factory {
        RegisterEstadiaCheckOutUseCase(
            databaseAdapter = get(),
            estadiaSharedWriteDataSource = get(),
            atendimentoSharedWriteDataSource = get(),
        )
    }

    factory {
        UndoRegisterEstadiaCheckOutUseCase(
            databaseAdapter = get(),
            estadiaSharedWriteDataSource = get(),
            atendimentoSharedWriteDataSource = get(),
        )
    }
}
