package com.fstengineering.leasilycrm.imovelOcupacao.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelPeriodoOcupado
import com.fstengineering.leasilycrm.imovelOcupacao.infra.projections.PeriodoOcupadoProjection

fun PeriodoOcupadoProjection.toValueObject() = ImovelPeriodoOcupado(
    id = id,
    clienteId = clienteId,
    checkInDateTime = checkInDateTime,
    checkOutDateTime = checkOutDateTime,
)
