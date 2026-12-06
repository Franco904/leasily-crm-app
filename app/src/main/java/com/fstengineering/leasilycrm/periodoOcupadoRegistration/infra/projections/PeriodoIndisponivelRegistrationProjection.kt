package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections

import androidx.room.Embedded
import androidx.room.Relation
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelOrm

/**
 * Período indisponível a editar, com o Imóvel (com a foto principal) lido numa única transação. A
 * relação traz também o excluído; o descarte é do mapper.
 */
data class PeriodoIndisponivelRegistrationProjection(
    @Embedded val periodoIndisponivel: EstadiaOrm,
    @Relation(
        parentColumn = "property_id",
        entityColumn = "id",
        entity = ImovelOrm::class,
        projection = [
            "id", "property_type_id", "neighborhood", "street_address", "number", "is_deleted",
        ],
    )
    val imovel: PeriodoOcupadoImovelProjection?,
)
