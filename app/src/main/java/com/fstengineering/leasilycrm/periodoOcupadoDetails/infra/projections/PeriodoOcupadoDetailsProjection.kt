package com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.projections

import androidx.room.ColumnInfo
import androidx.room.Relation
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ClienteOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ImovelOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.MovimentacaoFinanceiraOrm

/**
 * Período Ocupado com tudo que a tela de detalhes exibe, lido numa única transação: colunas da
 * Estadia e as relações (arquivos, Movimentações financeiras, Imóvel com as fotos e Cliente) que
 * o Room carrega em lote. As relações trazem também os registros excluídos; o mapper descarta
 * esses.
 */
data class PeriodoOcupadoDetailsProjection(
    val id: Long,
    @ColumnInfo(name = "property_id") val imovelId: Long,
    @ColumnInfo(name = "tenant_id") val clienteId: Long?,
    @ColumnInfo(name = "vehicle_make") val vehicleMake: String?,
    @ColumnInfo(name = "vehicle_color") val vehicleColor: String?,
    @ColumnInfo(name = "vehicle_license_plate") val vehicleLicensePlate: String?,
    val guests: Int?,
    @ColumnInfo(name = "check_in_date_time") val checkInDateTime: AppDateTime,
    @ColumnInfo(name = "check_out_date_time") val checkOutDateTime: AppDateTime,
    @ColumnInfo(name = "is_auto_check_in") val isAutoCheckIn: Boolean?,
    @ColumnInfo(name = "is_auto_check_out") val isAutoCheckOut: Boolean?,
    @ColumnInfo(name = "total_price") val totalPrice: AppDecimal?,
    val commission: AppDecimal?,
    val observations: String?,
    val status: Int?,
    @Relation(
        parentColumn = "id",
        entityColumn = "stay_id",
        entity = EstadiaFileOrm::class,
        projection = ["stay_file_uri", "stay_file_name"],
    )
    val files: List<EstadiaFileProjection>,
    @Relation(
        parentColumn = "id",
        entityColumn = "stay_id",
        entity = MovimentacaoFinanceiraOrm::class,
        projection = ["id", "transfer_date", "amount", "description"],
    )
    val movimentacoesFinanceiras: List<MovimentacaoFinanceiraProjection>,
    @Relation(
        parentColumn = "property_id",
        entityColumn = "id",
        entity = ImovelOrm::class,
        projection = [
            "id", "property_type_id", "neighborhood", "street_address", "number", "is_deleted",
        ],
    )
    val imovel: ImovelProjection?,
    @Relation(
        parentColumn = "tenant_id",
        entityColumn = "id",
        entity = ClienteOrm::class,
        projection = ["id", "name", "city", "is_deleted"],
    )
    val cliente: ClienteProjection?,
)

data class EstadiaFileProjection(
    @ColumnInfo(name = "stay_file_uri") val uriString: String,
    @ColumnInfo(name = "stay_file_name") val name: String,
)

data class MovimentacaoFinanceiraProjection(
    val id: Long,
    @ColumnInfo(name = "transfer_date") val date: AppDate,
    val amount: AppDecimal,
    val description: String?,
)

data class ImovelProjection(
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

data class ClienteProjection(
    val id: Long,
    val name: String,
    val city: String?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
)
