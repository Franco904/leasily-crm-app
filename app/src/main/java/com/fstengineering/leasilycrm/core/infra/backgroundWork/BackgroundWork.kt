package com.fstengineering.leasilycrm.core.infra.backgroundWork

import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.fstengineering.leasilycrm.core.infra.backgroundWork.workers.BootstrappingWorker

fun WorkManager.enqueueBootstrappingWorker() {
    val workerConstraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.UNMETERED) // only runs when connected to Wi-Fi
        .build()

    val workRequest = OneTimeWorkRequestBuilder<BootstrappingWorker>()
        .setConstraints(workerConstraints)
        .build()

    enqueueUniqueWork(
        uniqueWorkName = BootstrappingWorker.uniqueName,
        existingWorkPolicy = ExistingWorkPolicy.REPLACE,
        request = workRequest,
    )
}
