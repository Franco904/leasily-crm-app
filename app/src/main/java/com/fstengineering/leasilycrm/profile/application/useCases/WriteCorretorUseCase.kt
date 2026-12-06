package com.fstengineering.leasilycrm.profile.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.profile.application.repositories.CorretorCommandRepository
import com.fstengineering.leasilycrm.profile.domain.entities.Corretor

class WriteCorretorUseCase(
    private val repository: CorretorCommandRepository,
) {
    suspend operator fun invoke(creciNumber: String?): AppResult<Unit> {
        val corretor = Corretor.parse(creciNumber = creciNumber)
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { it },
            )

        return repository.update(corretor)
    }
}
