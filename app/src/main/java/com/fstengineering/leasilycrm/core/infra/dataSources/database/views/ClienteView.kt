package com.fstengineering.leasilycrm.core.infra.dataSources.database.views

import androidx.room.ColumnInfo
import androidx.room.DatabaseView
import androidx.room.PrimaryKey
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime

@DatabaseView(
    viewName = "clientes_read_view",
    value = """
        SELECT
            base.*,
            CASE
                WHEN base.has_no_estadias OR (NOT base.has_upcoming_check_out AND base.has_unfinished_atendimento) THEN 0
                WHEN base.has_upcoming_check_out THEN 1
                ELSE 2
            END AS status
        FROM (
            SELECT
            t.*,
            NOT EXISTS (
                SELECT 1 FROM estadias s
                WHERE (s.cliente_id = t.id AND s.is_deleted = 0)
            ) AS has_no_estadias,
            EXISTS (
                SELECT 1 FROM atendimentos a
                WHERE (a.cliente_id = t.id AND a.is_deleted = 0)
                AND a.is_finished = 0
            ) AS has_unfinished_atendimento,
            EXISTS (
                SELECT 1 FROM estadias s
                WHERE (s.cliente_id = t.id AND s.is_deleted = 0)
                AND (s.status = 0 OR s.status = 1)
            ) AS has_upcoming_check_out
            FROM clientes t
        ) AS base
    """
)
data class ClienteView(
    @PrimaryKey val id: Long?,
    @ColumnInfo(name = "create_date_time") val createDateTime: AppDateTime,
    @ColumnInfo(name = "update_date_time") val updateDateTime: AppDateTime,
    val tag: String?,
    val name: String,
    val city: String?,
    @ColumnInfo(name = "identity_document") val identityDocument: String?,
    val phone: String?,
    val email: String?,
    @ColumnInfo(name = "contact_origin") val contactOrigin: String?,
    val observations: String?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    @ColumnInfo(name = "contract_version") val contractVersion: Int,
    val status: Int,
    @ColumnInfo(name = "has_unfinished_atendimento") val hasUnfinishedAtendimento: Boolean = false,
    @ColumnInfo(name = "has_upcoming_check_out") val hasUnfinishedEstadia: Boolean = false,
)
