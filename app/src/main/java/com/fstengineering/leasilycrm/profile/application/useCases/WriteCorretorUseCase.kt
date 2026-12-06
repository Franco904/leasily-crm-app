package com.fstengineering.leasilycrm.profile.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.api.CorretorApi
import com.fstengineering.leasilycrm.core.infra.api.requestDtos.corretor.UpdateCorretorDto
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.profile.domain.entities.Corretor

class WriteCorretorUseCase(
    private val corretorLocalStorage: CorretorLocalStorage,
    private val corretorApi: CorretorApi,
) {
    suspend operator fun invoke(creciNumber: String?): AppResult<Unit> {
        val corretor = Corretor.parse(creciNumber = creciNumber)
            .fold(
                onError = { return AppResult.Error(error = it) },
                onSuccess = { it },
            )

        val validCreciNumber = corretor.creci?.value

        corretorLocalStorage.saveCreci(creciNumber = validCreciNumber)
            .onError { return AppResult.Error(error = it) }

        corretorApi.update(updateCorretorDto = UpdateCorretorDto(creciNumber = validCreciNumber))
            .onError { error ->
                corretorLocalStorage.saveUpdatePending()

                return AppResult.Error(error = error)
            }
            .onSuccess {
                corretorLocalStorage.saveUpdateSynced()
                    .onError { return AppResult.Error(error = it) }
            }

        return AppResult.Success(data = Unit)
    }
}
