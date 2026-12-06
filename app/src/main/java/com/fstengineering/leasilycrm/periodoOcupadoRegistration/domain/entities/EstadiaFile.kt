package com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import kotlinx.collections.immutable.toPersistentList

class EstadiaFile private constructor(
    val id: Long?,
    val uriString: String,
    val name: String,
) {
    companion object {
        fun parse(
            id: Long? = null,
            uriString: String,
            name: String,
        ): AppResult<EstadiaFile> {
            val errors = mutableListOf<DomainError>()

            if (uriString.isBlank()) errors.add(DomainError.EstadiaFileUri.Required)
            if (name.isBlank()) errors.add(DomainError.EstadiaFileName.Required)

            if (errors.isNotEmpty()) return AppResult.Error(ValidationErrors(errors.toPersistentList()))

            return AppResult.Success(data = EstadiaFile(id = id, uriString = uriString, name = name))
        }
    }
}
