package com.fstengineering.leasilycrm.testUtils.fakes

import android.content.ContentValues
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.MovimentacaoFinanceiraOrm
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoReadModel
import kotlinx.coroutines.flow.first
import org.amshove.kluent.shouldBeInstanceOf

/**
 * Insere a linha da Estadia como está, sem passar pela factory do agregado, e devolve o seu id. Serve
 * aos testes que precisam de um estado que nenhum DataSource grava (ex.: Período indisponível com
 * `status` preenchido, linha excluída).
 */
fun AppDatabase.insertEstadiaOrm(estadia: EstadiaOrm): Long = insertRow(
    table = "estadias",
    values = ContentValues().apply {
        estadia.id?.let { put("id", it) }
        put("create_date_time", estadia.createDateTime.toEpochMillisUTC())
        put("update_date_time", estadia.updateDateTime.toEpochMillisUTC())
        put("vehicle_make", estadia.vehicleMake)
        put("vehicle_color", estadia.vehicleColor)
        put("vehicle_license_plate", estadia.vehicleLicensePlate)
        put("guests", estadia.guests)
        put("check_in_date_time", estadia.checkInDateTime.toEpochMillisUTC())
        put("check_out_date_time", estadia.checkOutDateTime.toEpochMillisUTC())
        put("is_auto_check_in", estadia.isAutoCheckIn)
        put("is_auto_check_out", estadia.isAutoCheckOut)
        put("total_price", estadia.totalPrice?.toString())
        put("commission", estadia.commission?.toString())
        put("observations", estadia.observations)
        put("is_deleted", estadia.isDeleted)
        put("status", estadia.status)
        put("imovel_id", estadia.imovelId)
        put("cliente_id", estadia.clienteId)
        put("contract_version", estadia.contractVersion)
    },
)

/** Insere a linha do arquivo da Estadia como está e devolve o seu id. */
fun AppDatabase.insertEstadiaFileOrm(file: EstadiaFileOrm): Long = insertRow(
    table = "estadia_files",
    values = ContentValues().apply {
        file.id?.let { put("id", it) }
        put("estadia_file_uri", file.estadiaFileUri)
        put("estadia_file_name", file.estadiaFileName)
        put("estadia_id", file.estadiaId)
    },
)

/** Insere a linha da Movimentação financeira como está e devolve o seu id. */
fun AppDatabase.insertMovimentacaoFinanceiraOrm(movimentacao: MovimentacaoFinanceiraOrm): Long =
    insertRow(
        table = "movimentacoes_financeiras",
        values = ContentValues().apply {
            movimentacao.id?.let { put("id", it) }
            put("transfer_date", movimentacao.transferDate.toEpochMillisUTC())
            put("amount", movimentacao.amount.toString())
            put("description", movimentacao.description)
            put("estadia_id", movimentacao.estadiaId)
        },
    )

/**
 * Lê o `id` do [StatusEstadia] do Período Ocupado pelo `PeriodoOcupadoDetailsReadDataSource`; nulo
 * se ele não existe ou foi excluído.
 */
suspend fun AppDatabase.selectEstadiaStatus(estadiaId: Long): Int? =
    periodoOcupadoDetailsReadDataSource().watchPeriodoOcupado(estadiaId).first()
        .shouldBeInstanceOf<AppResult.Success<PeriodoOcupadoReadModel?>>().data
        ?.let { periodoOcupado ->
            when {
                periodoOcupado.isCheckOutDone -> StatusEstadia.CheckOutDone
                periodoOcupado.isCheckInDone -> StatusEstadia.CheckInDone
                else -> StatusEstadia.Upcoming
            }.id
        }

/** Diz se o Período Ocupado existe e não está excluído. */
suspend fun AppDatabase.existsEstadiaNotDeleted(estadiaId: Long): Boolean =
    periodoOcupadoDetailsReadDataSource().watchPeriodoOcupado(estadiaId).first()
        .shouldBeInstanceOf<AppResult.Success<PeriodoOcupadoReadModel?>>().data != null

fun AppDatabase.insertRow(table: String, values: ContentValues): Long {
    val id = openHelper.writableDatabase.insert(table, SQLITE_CONFLICT_REPLACE, values)

    // A escrita crua não passa pelo Room: sem o refresh, os Flows observados não re-emitem.
    invalidationTracker.refreshVersionsAsync()

    return id
}

private const val SQLITE_CONFLICT_REPLACE = 5
