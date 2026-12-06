package com.fstengineering.leasilycrm.imovelDashboard.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelPeriodoOcupado
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.adapters.ExceptionLogger
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelSummaryReadModel
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ProprietarioReadModel
import com.fstengineering.leasilycrm.imovelDashboard.infra.projections.ImovelDashboardProjection
import com.fstengineering.leasilycrm.imovelDashboard.infra.projections.PeriodoOcupadoProjection
import com.fstengineering.leasilycrm.imovelDashboard.infra.projections.ProprietarioProjection

/**
 * Resumo do Imóvel para o painel.
 *
 * Proprietário excluído vira `null` no read model e é registrado em log, sem interromper a leitura.
 */
fun ImovelDashboardProjection.toReadModel(): ImovelSummaryReadModel {
    val activeProprietario = requireNotNull(proprietario).takeUnless { it.isDeleted }
        ?: run {
            ExceptionLogger.logMasked("Proprietário excluído no Imóvel $id")
            null
        }

    return ImovelSummaryReadModel(
        id = id,
        proprietario = activeProprietario?.toReadModel(),
        type = requireNotNull(ImovelType.fromId(typeId)),
        neighborhood = neighborhood,
        streetAddress = streetAddress,
        number = number,
        mainPictureUriString = mainPictureUriString,
    )
}

fun PeriodoOcupadoProjection.toValueObject() = ImovelPeriodoOcupado(
    id = id,
    clienteId = clienteId,
    checkInDateTime = checkInDateTime,
    checkOutDateTime = checkOutDateTime,
)

private fun ProprietarioProjection.toReadModel() = ProprietarioReadModel(id = id, name = name)
