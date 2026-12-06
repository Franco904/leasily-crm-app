package com.fstengineering.leasilycrm.profile.infra.mappers

import com.fstengineering.leasilycrm.core.infra.localStorage.encrypted.EncryptedPreferences
import com.fstengineering.leasilycrm.profile.application.models.CorretorReadModel

fun EncryptedPreferences.toReadModel(): CorretorReadModel? {
    if (name == null || profilePictureUrl == null) return null

    return CorretorReadModel(
        name = name,
        creci = creciNumber,
        profilePictureUrl = profilePictureUrl,
    )
}
