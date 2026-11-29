package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.infra.adapters.CredentialManagerAdapter
import com.fstengineering.leasilycrm.core.infra.adapters.CurrentActivityTracker
import org.koin.dsl.module

val presentationModule = module {
    single { CurrentActivityTracker() }
    single {
        CredentialManagerAdapter(connectivityAdapter = get(), currentActivityTracker = get())
    }
}
