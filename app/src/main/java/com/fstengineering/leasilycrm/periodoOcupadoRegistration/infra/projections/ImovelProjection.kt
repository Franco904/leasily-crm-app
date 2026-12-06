package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections

data class ImovelProjection(
    val id: Long,
    val typeId: Long,
    val neighborhood: String,
    val streetAddress: String,
    val number: Int?,
    val mainPictureUriString: String?,
)
