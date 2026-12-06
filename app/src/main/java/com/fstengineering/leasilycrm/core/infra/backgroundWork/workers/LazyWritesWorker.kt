package com.fstengineering.leasilycrm.core.infra.backgroundWork.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.repositories.CorretorSyncRepository

class LazyWritesWorker(
    applicationContext: Context,
    workerParameters: WorkerParameters,
    private val corretorSyncRepository: CorretorSyncRepository,
) : CoroutineWorker(applicationContext, workerParameters) {
    override suspend fun doWork(): Result {
        return corretorSyncRepository.retryUpdate()
            .fold(
                onError = { Result.retry() },
                onSuccess = { Result.success() },
            )
    }

    companion object {
        val uniqueName: String = LazyWritesWorker::class.java.name
    }
}
