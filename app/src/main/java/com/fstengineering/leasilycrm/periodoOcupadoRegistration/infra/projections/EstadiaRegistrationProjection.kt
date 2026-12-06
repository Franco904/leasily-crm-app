package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ClienteOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelPictureOrm

/**
 * Estadia a editar, com arquivos, Imóvel (com a foto principal) e Cliente lidos numa única
 * transação. As relações trazem também os excluídos; o descarte é do mapper.
 */
data class EstadiaRegistrationProjection(
    @Embedded val estadia: EstadiaOrm,
    @Relation(
        parentColumn = "id",
        entityColumn = "estadia_id",
        entity = EstadiaFileOrm::class,
        projection = ["id", "estadia_file_uri", "estadia_file_name"],
    )
    val files: List<EstadiaFileProjection>,
    @Relation(
        parentColumn = "imovel_id",
        entityColumn = "id",
        entity = ImovelOrm::class,
        projection = [
            "id", "imovel_type_id", "neighborhood", "street_address", "number", "is_deleted",
        ],
    )
    val imovel: PeriodoOcupadoImovelProjection?,
    @Relation(
        parentColumn = "cliente_id",
        entityColumn = "id",
        entity = ClienteOrm::class,
        projection = ["id", "name", "city", "is_deleted"],
    )
    val cliente: EstadiaClienteProjection?,
)

data class EstadiaFileProjection(
    val id: Long,
    @ColumnInfo(name = "estadia_file_uri") val uriString: String,
    @ColumnInfo(name = "estadia_file_name") val name: String,
)

data class PeriodoOcupadoImovelProjection(
    val id: Long,
    @ColumnInfo(name = "imovel_type_id") val typeId: Long,
    val neighborhood: String,
    @ColumnInfo(name = "street_address") val streetAddress: String,
    val number: Int?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    @Relation(
        parentColumn = "id",
        entityColumn = "imovel_id",
        entity = ImovelPictureOrm::class,
        projection = ["imovel_picture_uri", "is_main_picture"],
    )
    val files: List<ImovelPictureProjection>,
)

data class ImovelPictureProjection(
    @ColumnInfo(name = "imovel_picture_uri") val uriString: String,
    @ColumnInfo(name = "is_main_picture") val isMainPicture: Boolean,
)

data class EstadiaClienteProjection(
    val id: Long,
    val name: String,
    val city: String?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
)
