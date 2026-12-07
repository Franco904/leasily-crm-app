package com.fstengineering.leasilycrm.clienteRegistration.domain.entities

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.toDomainErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.Email
import com.fstengineering.leasilycrm.core.domain.valueObjects.Name
import com.fstengineering.leasilycrm.core.domain.valueObjects.Phone
import kotlinx.collections.immutable.toPersistentList

class Cliente private constructor(
    val id: Long?,
    val createDateTime: AppDateTime?,
    val tag: String?,
    val name: Name,
    val city: String?,
    val identityDocument: String?,
    val phone: Phone?,
    val email: Email?,
    val origemContato: String?,
    val observations: String?,
) {
    companion object {
        fun parse(
            id: Long?,
            createDateTime: AppDateTime?,
            tag: String?,
            name: String?,
            city: String?,
            identityDocument: String?,
            phone: String?,
            email: String?,
            origemContato: String?,
            observations: String?,
        ): AppResult<Cliente> {
            val errors = mutableListOf<DomainError>()

            if (name == null) errors.add(DomainError.Name.Required)

            val parsedName = name?.let { Name.parse(name) }
                ?.fold(onError = { errors.addAll(it.toDomainErrors()); null }, onSuccess = { it })

            val parsedPhone = phone?.let { Phone.parse(it) }
                ?.fold(onError = { errors.addAll(it.toDomainErrors()); null }, onSuccess = { it })

            val parsedEmail = email?.let { Email.parse(it) }
                ?.fold(onError = { errors.addAll(it.toDomainErrors()); null }, onSuccess = { it })

            if (errors.isNotEmpty() || parsedName == null) {
                return AppResult.Error(ValidationErrors(errors.toPersistentList()))
            }

            val parsed = Cliente(
                id = id,
                createDateTime = createDateTime,
                tag = tag,
                name = parsedName,
                city = city,
                identityDocument = identityDocument,
                phone = parsedPhone,
                email = parsedEmail,
                origemContato = origemContato,
                observations = observations,
            )

            return AppResult.Success(data = parsed)
        }
    }
}
