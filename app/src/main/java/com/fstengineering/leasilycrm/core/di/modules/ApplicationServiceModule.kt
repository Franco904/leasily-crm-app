package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.application.services.CorretorSessionService
import org.koin.dsl.module

val applicationServiceModule = module {
    single {
        CorretorSessionService(
            corretorSessionSharedStore = get(),
            corretorApi = get(),
        )
    }
}
