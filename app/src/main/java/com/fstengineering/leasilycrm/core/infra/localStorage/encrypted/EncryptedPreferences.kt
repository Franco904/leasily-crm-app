package com.fstengineering.leasilycrm.core.infra.localStorage.encrypted

import io.ktor.http.Cookie
import kotlinx.serialization.Serializable

@Serializable
data class EncryptedPreferences(
    val sessionCookie: Cookie? = null,
    val remoteId: Long? = null,
    val name: String? = null,
    val creciNumber: String? = null,
    val profilePictureUrl: String? = null,
    val corretorContractVersion: Int? = null,
    val corretorSyncStateId: Int? = null,
)
