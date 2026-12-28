package com.fstengineering.leasilycrm.core.di.modules

import com.fstengineering.leasilycrm.core.infra.backgroundWork.workers.BootstrappingWorker
import org.koin.androidx.workmanager.dsl.worker
import org.koin.dsl.module

val workerModule = module {
    worker<BootstrappingWorker> {
        BootstrappingWorker(
            applicationContext = get(),
            workerParameters = get(),
        )
    }
}
