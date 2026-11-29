package com.fstengineering.leasilycrm.imovelRegistration.presentation.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.presentation.models.ImovelPriceUiState

data class ImovelPriceDraftFormUiState(
    val id: Long? = null,
    val startDate: AppDate? = null,
    val endDate: AppDate? = null,
    val amount: AppDecimal? = null,
) {
    /** Preço pronto para salvar, ou `null` enquanto faltar a data inicial, a final ou o valor. */
    fun toSavedUiState(): ImovelPriceUiState? {
        if (startDate == null || endDate == null || amount == null) return null

        return ImovelPriceUiState(
            id = id,
            startDate = startDate,
            endDate = endDate,
            amount = amount,
        )
    }

    companion object {
        fun fromSavedUiState(saved: ImovelPriceUiState) = ImovelPriceDraftFormUiState(
            id = saved.id,
            startDate = saved.startDate,
            endDate = saved.endDate,
            amount = saved.amount,
        )
    }
}
