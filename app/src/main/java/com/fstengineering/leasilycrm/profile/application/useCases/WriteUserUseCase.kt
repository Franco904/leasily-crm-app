package com.fstengineering.leasilycrm.profile.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.profile.application.repositories.UserCommandRepository
import com.fstengineering.leasilycrm.profile.domain.entities.User

class WriteUserUseCase(
    private val repository: UserCommandRepository,
) {
    suspend operator fun invoke(creciNumber: String?): AppResult<Unit> {
        val user = User.parse(creciNumber = creciNumber)
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { it },
            )

        return repository.update(user)
    }
}
