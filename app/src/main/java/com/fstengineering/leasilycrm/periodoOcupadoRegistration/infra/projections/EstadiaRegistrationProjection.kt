package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ClienteOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelOrm

/**
 * Estadia a editar, com arquivos, Imóvel (com a foto principal) e Cliente lidos numa única
 * transação. As relações trazem também os excluídos; o descarte é do mapper.
 */
data class EstadiaRegistrationProjection(
    @Embedded val estadia: EstadiaOrm,
    @Relation(
        parentColumn = "id",
        entityColumn = "stay_id",
        entity = EstadiaFileOrm::class,
        projection = ["id", "stay_file_uri", "stay_file_name"],
    )
    val files: List<EstadiaFileProjection>,
    @Relation(
        parentColumn = "property_id",
        entityColumn = "id",
        entity = ImovelOrm::class,
        projection = [
            "id", "property_type_id", "neighborhood", "street_address", "number", "is_deleted",
        ],
    )
    val imovel: PeriodoOcupadoImovelProjection?,
    @Relation(
        parentColumn = "tenant_id",
        entityColumn = "id",
        entity = ClienteOrm::class,
        projection = ["id", "name", "city", "is_deleted"],
    )
    val cliente: EstadiaClienteProjection?,
)

data class EstadiaFileProjection(
    val id: Long,
    @ColumnInfo(name = "stay_file_uri") val uriString: String,
    @ColumnInfo(name = "stay_file_name") val name: String,
)

data class PeriodoOcupadoImovelProjection(
    val id: Long,
    @ColumnInfo(name = "property_type_id") val typeId: Long,
    val neighborhood: String,
    @ColumnInfo(name = "street_address") val streetAddress: String,
    val number: Int?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    @Relation(
        parentColumn = "id",
        entityColumn = "property_id",
        entity = ImovelFileOrm::class,
        projection = ["property_file_uri", "is_main_picture"],
    )
    val files: List<ImovelFileProjection>,
)

data class ImovelFileProjection(
    @ColumnInfo(name = "property_file_uri") val uriString: String,
    @ColumnInfo(name = "is_main_picture") val isMainPicture: Boolean,
)

data class EstadiaClienteProjection(
    val id: Long,
    val name: String,
    val city: String?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
)
