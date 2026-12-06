package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.infra.inMemory.InMemoryStorage
import org.koin.dsl.module

val inMemoryStorageModule = module {
    single { InMemoryStorage() }
}
